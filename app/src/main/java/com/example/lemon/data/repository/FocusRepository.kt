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

    companion object {
        // SimpleDateFormat is not thread-safe; create per-call instead of sharing a static instance.
        private fun newDateFormat(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun getTodayDateString(calendar: Calendar = Calendar.getInstance()): String =
            newDateFormat().format(calendar.time)

        fun get7DaysAgoDateString(calendar: Calendar = Calendar.getInstance()): String {
            val cal = (calendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -6)
            }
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
                currentMinutes >= startMinutes || currentMinutes < endMinutes
            } else {
                currentMinutes in startMinutes until endMinutes
            }
        } catch (_: Exception) {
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

    // ── Daily Usage ──────────────────────────────────────────────────────────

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

    // ── App Config ───────────────────────────────────────────────────────────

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

    // ── Cooling-Off Logic (FR-5) ─────────────────────────────────────────────

    /**
     * Requests a daily limit change.
     * Increases trigger a cooling-off delay and return false; reductions apply immediately and return true.
     */
    suspend fun requestDailyLimitChange(newLimitSeconds: Int): Boolean {
        val config = getAppConfigDirect()
        val now = System.currentTimeMillis()

        return if (newLimitSeconds > config.dailyLimitSeconds) {
            val coolingOffMs = config.coolingOffMinutes * 60_000L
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

    /** Aborts a pending limit increase during the cooling-off window. */
    suspend fun cancelPendingConfigChange() {
        val config = getAppConfigDirect()
        appConfigDao.upsertConfig(
            config.copy(pendingDailyLimitSeconds = null, coolingOffEndTime = 0L)
        )
    }

    /**
     * Promotes a pending limit increase once its cooling-off timestamp has elapsed.
     */
    suspend fun checkAndApplyCoolingOff(): AppConfigEntity {
        val config = getAppConfigDirect()
        val now = System.currentTimeMillis()
        val pending = config.pendingDailyLimitSeconds ?: return config

        return if (config.coolingOffEndTime > 0L && now >= config.coolingOffEndTime) {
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

    // ── Session Logs (FR-7) ──────────────────────────────────────────────────

    /**
     * Opens a session record and returns its generated row id.
     * Call [finaliseSession] when the user leaves the monitored app.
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
            durationSeconds = 0,
            declaredIntent = declaredIntent
        )
    )

    /** Stamps the real end-time and computed duration on an existing session row. */
    suspend fun finaliseSession(sessionId: Long, endTime: Long) {
        val existing = sessionLogDao.getSessionById(sessionId) ?: return
        val safeEnd = endTime.coerceAtLeast(existing.startTime)
        val durationSecs = ((safeEnd - existing.startTime) / 1000L).toInt().coerceAtLeast(0)
        sessionLogDao.updateSession(
            existing.copy(
                endTime = safeEnd,
                durationSeconds = durationSecs
            )
        )
    }

    fun get7DaySessionLogsFlow(): Flow<List<SessionLogEntity>> {
        val sevenDaysAgoMs = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L
        return sessionLogDao.getSessionsSinceFlow(sevenDaysAgoMs)
    }
}
