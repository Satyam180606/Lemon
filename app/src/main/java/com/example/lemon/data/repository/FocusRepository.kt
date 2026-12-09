package com.example.lemon.data.repository

import android.content.Context
import com.example.lemon.data.local.AppDatabase
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.DailyUsageEntity
import com.example.lemon.data.local.entity.SessionLogEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class FocusRepository(context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val dailyUsageDao = db.dailyUsageDao()
    private val appConfigDao = db.appConfigDao()
    private val sessionLogDao = db.sessionLogDao()

    // ─────────────────────────────────────────────
    // Date helpers
    // ─────────────────────────────────────────────

    companion object {
        // SimpleDateFormat is not thread-safe and several coroutines hit this concurrently,
        // so build one per call. Locale.US guarantees ASCII digits for the date key.
        private fun newDateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun getTodayDateString(calendar: Calendar = Calendar.getInstance()): String =
            newDateFormat().format(calendar.time)

        fun get7DaysAgoDateString(calendar: Calendar = Calendar.getInstance()): String {
            val cal = calendar.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, -6)
            return newDateFormat().format(cal.time)
        }

        /** Returns true when [now] falls inside the wind-down lockout window. */
        fun isWindDownActive(
            now: Calendar = Calendar.getInstance(),
            startTimeStr: String = "22:30",
            endTimeStr: String = "07:00"
        ): Boolean = try {
            val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val (sh, sm) = startTimeStr.split(":").map { it.toInt() }
            val (eh, em) = endTimeStr.split(":").map { it.toInt() }
            val startMinutes = sh * 60 + sm
            val endMinutes = eh * 60 + em
            if (startMinutes > endMinutes) {
                // Spans midnight, e.g. 22:30 → 07:00
                currentMinutes >= startMinutes || currentMinutes < endMinutes
            } else {
                currentMinutes in startMinutes until endMinutes
            }
        } catch (e: Exception) {
            false
        }

        fun isPackageMonitored(packageName: String, config: AppConfigEntity): Boolean {
            return when (packageName) {
                "com.instagram.android" -> config.monitorInstagram
                "com.snapchat.android" -> config.monitorSnapchat
                "com.google.android.youtube" -> config.monitorYoutube
                else -> false
            }
        }
    }

    // ─────────────────────────────────────────────
    // Daily Usage
    // ─────────────────────────────────────────────

    /** Follows the calendar: switches to the new day's row automatically after midnight. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTodayUsageFlow(): Flow<DailyUsageEntity> =
        flow {
            while (true) {
                emit(getTodayDateString())
                delay(15_000L)
            }
        }
            .distinctUntilChanged()
            .flatMapLatest { today ->
                dailyUsageDao.getByDateFlow(today).map { it ?: DailyUsageEntity(date = today) }
            }

    suspend fun getTodayUsageDirect(): DailyUsageEntity {
        val today = getTodayDateString()
        return dailyUsageDao.getByDate(today) ?: DailyUsageEntity(date = today)
    }

    /** Adds [seconds] of usage for [packageName] to today's shared pool (atomic). */
    suspend fun addUsage(packageName: String, seconds: Int) {
        if (seconds <= 0) return
        val date = getTodayDateString()
        dailyUsageDao.ensureRow(DailyUsageEntity(date = date))
        dailyUsageDao.addSeconds(
            date = date,
            total = seconds,
            instagram = if (packageName == "com.instagram.android") seconds else 0,
            snapchat = if (packageName == "com.snapchat.android") seconds else 0,
            youtube = if (packageName == "com.google.android.youtube") seconds else 0,
            timestamp = System.currentTimeMillis()
        )
    }

    fun get7DayHistoryFlow(): Flow<List<DailyUsageEntity>> =
        dailyUsageDao.get7DayHistoryFlow(get7DaysAgoDateString())

    // ─────────────────────────────────────────────
    // App Config
    // ─────────────────────────────────────────────

    fun getAppConfigFlow(): Flow<AppConfigEntity> =
        appConfigDao.getConfigFlow().map { it ?: AppConfigEntity() }

    suspend fun getAppConfigDirect(): AppConfigEntity {
        return appConfigDao.getConfigDirect() ?: AppConfigEntity().also {
            appConfigDao.upsertConfig(it)
        }
    }

    suspend fun updateConfigDirect(config: AppConfigEntity) {
        appConfigDao.upsertConfig(config)
    }

    // ─────────────────────────────────────────────
    // Cooling-Off Logic (FR-5)
    // ─────────────────────────────────────────────

    /**
     * Requests a daily limit change.
     * - Increases trigger a 15-minute cooling-off delay; returns false (not applied yet).
     * - Decreases apply immediately; returns true.
     */
    suspend fun requestDailyLimitChange(newLimitSeconds: Int): Boolean {
        val config = getAppConfigDirect()
        val now = System.currentTimeMillis()

        return if (newLimitSeconds > config.dailyLimitSeconds) {
            val coolingOffMs = config.coolingOffMinutes * 60 * 1000L
            appConfigDao.upsertConfig(
                config.copy(
                    pendingDailyLimitSeconds = newLimitSeconds,
                    coolingOffEndTime = now + coolingOffMs
                )
            )
            false
        } else {
            appConfigDao.upsertConfig(
                config.copy(
                    dailyLimitSeconds = newLimitSeconds,
                    pendingDailyLimitSeconds = null,
                    coolingOffEndTime = 0L
                )
            )
            true
        }
    }

    /** Abort a pending limit increase during cooling-off window. */
    suspend fun cancelPendingConfigChange() {
        val config = getAppConfigDirect()
        appConfigDao.upsertConfig(
            config.copy(pendingDailyLimitSeconds = null, coolingOffEndTime = 0L)
        )
    }

    /**
     * Called every monitoring tick. If a cooling-off period has elapsed,
     * promotes the pending limit to active and clears the pending state.
     */
    suspend fun checkAndApplyCoolingOff(): AppConfigEntity {
        val config = getAppConfigDirect()
        val now = System.currentTimeMillis()
        val pending = config.pendingDailyLimitSeconds ?: return config

        return if (now >= config.coolingOffEndTime) {
            val updated = config.copy(
                dailyLimitSeconds = pending,
                pendingDailyLimitSeconds = null,
                coolingOffEndTime = 0L
            )
            appConfigDao.upsertConfig(updated)
            updated
        } else {
            config
        }
    }

    // ─────────────────────────────────────────────
    // Session Logs (FR-7)
    // ─────────────────────────────────────────────

    /**
     * Opens a session record and returns its generated row id.
     * endTime is set equal to startTime here; call [finaliseSession] on close.
     */
    suspend fun openSession(
        packageName: String,
        startTime: Long,
        declaredIntent: String
    ): Long = sessionLogDao.insertSession(
        SessionLogEntity(
            packageName = packageName,
            startTime = startTime,
            endTime = startTime,
            declaredIntent = declaredIntent
        )
    )

    /** Stamps the real end time on an existing session row. */
    suspend fun finaliseSession(sessionId: Long, endTime: Long) {
        val existing = sessionLogDao.getSessionById(sessionId) ?: return
        val safeEnd = endTime.coerceAtLeast(existing.startTime)
        sessionLogDao.updateSession(
            existing.copy(
                endTime = safeEnd,
                durationSeconds = ((safeEnd - existing.startTime) / 1000L).toInt()
            )
        )
    }

    fun get7DaySessionLogsFlow(): Flow<List<SessionLogEntity>> {
        val sevenDaysAgoMs = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L
        return sessionLogDao.getSessionsSinceFlow(sevenDaysAgoMs)
    }
}
