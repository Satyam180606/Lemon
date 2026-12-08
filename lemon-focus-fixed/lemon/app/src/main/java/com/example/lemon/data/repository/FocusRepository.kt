package com.example.lemon.data.repository

import android.content.Context
import com.example.lemon.data.local.AppDatabase
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.DailyUsageEntity
import com.example.lemon.data.local.entity.SessionLogEntity
import kotlinx.coroutines.flow.Flow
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
        private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        fun getTodayDateString(calendar: Calendar = Calendar.getInstance()): String =
            dateFormat.format(calendar.time)

        fun get7DaysAgoDateString(calendar: Calendar = Calendar.getInstance()): String {
            val cal = calendar.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, -6)
            return dateFormat.format(cal.time)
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
    }

    // ─────────────────────────────────────────────
    // Daily Usage
    // ─────────────────────────────────────────────

    fun getTodayUsageFlow(): Flow<DailyUsageEntity> {
        val today = getTodayDateString()
        return dailyUsageDao.getByDateFlow(today).map { it ?: DailyUsageEntity(date = today) }
    }

    suspend fun getTodayUsageDirect(): DailyUsageEntity {
        val today = getTodayDateString()
        return dailyUsageDao.getByDate(today) ?: DailyUsageEntity(date = today)
    }

    suspend fun incrementUsage(packageName: String) {
        dailyUsageDao.incrementUsageForPackage(
            date = getTodayDateString(),
            packageName = packageName,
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
        sessionLogDao.updateSession(existing.copy(endTime = endTime))
    }

    fun get7DaySessionLogsFlow(): Flow<List<SessionLogEntity>> {
        val sevenDaysAgoMs = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L
        return sessionLogDao.getSessionsSinceFlow(sevenDaysAgoMs)
    }
}
