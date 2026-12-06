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
import java.util.Date
import java.util.Locale

class FocusRepository(context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val dailyUsageDao = db.dailyUsageDao()
    private val appConfigDao = db.appConfigDao()
    private val sessionLogDao = db.sessionLogDao()

    companion object {
        fun getTodayDateString(calendar: Calendar = Calendar.getInstance()): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return sdf.format(calendar.time)
        }

        fun get7DaysAgoDateString(calendar: Calendar = Calendar.getInstance()): String {
            val cal = calendar.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, -6)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return sdf.format(cal.time)
        }

        fun isWindDownActive(
            now: Calendar = Calendar.getInstance(),
            startTimeStr: String = "22:30",
            endTimeStr: String = "07:00"
        ): Boolean {
            try {
                val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

                val startParts = startTimeStr.split(":")
                val startMinutes = startParts[0].toInt() * 60 + startParts[1].toInt()

                val endParts = endTimeStr.split(":")
                val endMinutes = endParts[0].toInt() * 60 + endParts[1].toInt()

                return if (startMinutes > endMinutes) {
                    // Spans midnight (e.g. 22:30 to 07:00)
                    currentMinutes >= startMinutes || currentMinutes < endMinutes
                } else {
                    currentMinutes in startMinutes..<endMinutes
                }
            } catch (e: Exception) {
                return false
            }
        }
    }

    fun getTodayUsageFlow(): Flow<DailyUsageEntity> {
        val today = getTodayDateString()
        return dailyUsageDao.getByDateFlow(today).map { it ?: DailyUsageEntity(date = today) }
    }

    suspend fun getTodayUsageDirect(): DailyUsageEntity {
        val today = getTodayDateString()
        return dailyUsageDao.getByDate(today) ?: DailyUsageEntity(date = today)
    }

    fun getAppConfigFlow(): Flow<AppConfigEntity> {
        return appConfigDao.getConfigFlow().map { it ?: AppConfigEntity() }
    }

    suspend fun getAppConfigDirect(): AppConfigEntity {
        val config = appConfigDao.getConfigDirect()
        if (config == null) {
            val defaultConfig = AppConfigEntity()
            appConfigDao.upsertConfig(defaultConfig)
            return defaultConfig
        }
        return config
    }

    suspend fun ensureDefaultConfig() {
        if (appConfigDao.getConfigDirect() == null) {
            appConfigDao.upsertConfig(AppConfigEntity())
        }
    }

    suspend fun incrementUsage(packageName: String) {
        val today = getTodayDateString()
        val now = System.currentTimeMillis()
        dailyUsageDao.incrementUsageForPackage(today, packageName, now)
    }

    suspend fun recordSession(
        packageName: String,
        startTime: Long,
        endTime: Long,
        declaredIntent: String,
        blockedReason: String? = null
    ): Long {
        val log = SessionLogEntity(
            packageName = packageName,
            startTime = startTime,
            endTime = endTime,
            declaredIntent = declaredIntent,
            blockedReason = blockedReason
        )
        return sessionLogDao.insertSession(log)
    }

    suspend fun requestDailyLimitChange(newLimitSeconds: Int): Boolean {
        val config = getAppConfigDirect()
        val now = System.currentTimeMillis()

        return if (newLimitSeconds > config.dailyLimitSeconds) {
            // Cap increase triggers 15-minute Cooling-Off Delay (FR-5.1)
            val coolingOffMs = config.coolingOffMinutes * 60 * 1000L
            val updated = config.copy(
                pendingDailyLimitSeconds = newLimitSeconds,
                coolingOffEndTime = now + coolingOffMs
            )
            appConfigDao.upsertConfig(updated)
            false // Not applied immediately
        } else {
            // Stricter cap applies immediately
            val updated = config.copy(
                dailyLimitSeconds = newLimitSeconds,
                pendingDailyLimitSeconds = null,
                coolingOffEndTime = 0L
            )
            appConfigDao.upsertConfig(updated)
            true // Applied immediately
        }
    }

    suspend fun cancelPendingConfigChange() {
        val config = getAppConfigDirect()
        val updated = config.copy(
            pendingDailyLimitSeconds = null,
            coolingOffEndTime = 0L
        )
        appConfigDao.upsertConfig(updated)
    }

    suspend fun checkAndApplyCoolingOff(): AppConfigEntity {
        val config = getAppConfigDirect()
        val now = System.currentTimeMillis()

        if (config.pendingDailyLimitSeconds != null && config.coolingOffEndTime > 0L) {
            if (now >= config.coolingOffEndTime) {
                val updated = config.copy(
                    dailyLimitSeconds = config.pendingDailyLimitSeconds,
                    pendingDailyLimitSeconds = null,
                    coolingOffEndTime = 0L
                )
                appConfigDao.upsertConfig(updated)
                return updated
            }
        }
        return config
    }

    suspend fun updateConfigDirect(config: AppConfigEntity) {
        appConfigDao.upsertConfig(config)
    }

    fun get7DayHistoryFlow(): Flow<List<DailyUsageEntity>> {
        val startDate = get7DaysAgoDateString()
        return dailyUsageDao.get7DayHistoryFlow(startDate)
    }

    fun get7DaySessionLogsFlow(): Flow<List<SessionLogEntity>> {
        val sevenDaysAgoMs = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L
        return sessionLogDao.getSessionsSinceFlow(sevenDaysAgoMs)
    }
}
