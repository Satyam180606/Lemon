package com.example.lemon.data.repository

import android.content.Context
import com.example.lemon.data.local.AppDatabase
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.AppUsageEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity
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
    private val appUsageDao = db.appUsageDao()
    private val monitoredAppDao = db.monitoredAppDao()
    private val appConfigDao = db.appConfigDao()
    private val sessionLogDao = db.sessionLogDao()

    companion object {
        /** Always monitored; can't be removed. Everything else is user-added. */
        val DEFAULT_APPS = listOf(
            "com.instagram.android" to "Instagram",
            "com.snapchat.android" to "Snapchat",
            "com.google.android.youtube" to "YouTube"
        )
        val DEFAULT_PACKAGES: Set<String> = DEFAULT_APPS.map { it.first }.toSet()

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

        fun nextMidnightMillis(now: Calendar = Calendar.getInstance()): Long =
            (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

        /** The next moment the clock reads [hhMm] (today if still ahead, otherwise tomorrow). */
        fun nextTimeMillis(hhMm: String, now: Calendar = Calendar.getInstance()): Long {
            val parts = hhMm.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 7
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
        }

        /** Returns true when [now] falls inside the wind-down lockout window. */
        fun isWindDownActive(
            now: Calendar = Calendar.getInstance(),
            enabled: Boolean = true,
            startTimeStr: String = "22:30",
            endTimeStr: String = "07:00"
        ): Boolean {
            if (!enabled) return false
            return try {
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
    }

    // ── Monitored apps ───────────────────────────────────────────────────────

    fun getMonitoredAppsFlow(): Flow<List<MonitoredAppEntity>> = monitoredAppDao.getAllFlow()

    /** Idempotent: inserts any missing default app, never touches existing rows. */
    suspend fun ensureDefaultApps() {
        DEFAULT_APPS.forEachIndexed { index, (pkg, label) ->
            monitoredAppDao.insertIgnore(MonitoredAppEntity(packageName = pkg, label = label, addedAt = index.toLong()))
        }
    }

    suspend fun getMonitoredApp(packageName: String): MonitoredAppEntity? =
        monitoredAppDao.getByPackage(packageName)

    suspend fun addMonitoredApp(packageName: String, label: String) {
        monitoredAppDao.insertIgnore(MonitoredAppEntity(packageName = packageName, label = label))
    }

    suspend fun removeMonitoredApp(packageName: String) {
        if (packageName in DEFAULT_PACKAGES) return
        monitoredAppDao.delete(packageName)
    }

    // ── Cooling-off per app (FR-5) ───────────────────────────────────────────

    /**
     * Lowering a limit applies immediately (returns true).
     * Raising it waits out the cooling-off first (returns false).
     */
    suspend fun requestLimitChange(packageName: String, newLimitSeconds: Int): Boolean {
        val app = monitoredAppDao.getByPackage(packageName) ?: return false
        val now = System.currentTimeMillis()
        return if (newLimitSeconds > app.dailyLimitSeconds) {
            val coolingOffMs = getAppConfigDirect().coolingOffMinutes * 60_000L
            monitoredAppDao.upsert(
                app.copy(pendingLimitSeconds = newLimitSeconds, coolingOffEndTime = now + coolingOffMs)
            )
            false
        } else {
            monitoredAppDao.upsert(
                app.copy(dailyLimitSeconds = newLimitSeconds, pendingLimitSeconds = null, coolingOffEndTime = 0L)
            )
            true
        }
    }

    suspend fun cancelPendingLimitChange(packageName: String) {
        val app = monitoredAppDao.getByPackage(packageName) ?: return
        monitoredAppDao.upsert(app.copy(pendingLimitSeconds = null, coolingOffEndTime = 0L))
    }

    /** Promotes every raise whose cooling-off has elapsed. Cheap; safe to call often. */
    suspend fun applyElapsedCoolingOffs() {
        val now = System.currentTimeMillis()
        monitoredAppDao.getAll().forEach { app ->
            val pending = app.pendingLimitSeconds ?: return@forEach
            if (now >= app.coolingOffEndTime) {
                monitoredAppDao.upsert(
                    app.copy(dailyLimitSeconds = pending, pendingLimitSeconds = null, coolingOffEndTime = 0L)
                )
            }
        }
    }

    /** When the latest still-running cooling-off ends, or 0 if none is active. */
    suspend fun latestCoolingOffEnd(): Long {
        val now = System.currentTimeMillis()
        return monitoredAppDao.getAll()
            .filter { it.pendingLimitSeconds != null && it.coolingOffEndTime > now }
            .maxOfOrNull { it.coolingOffEndTime } ?: 0L
    }

    // ── Usage (per app, per day) ─────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTodayUsageFlow(): Flow<List<AppUsageEntity>> =
        dateTicker().flatMapLatest { today -> appUsageDao.getForDateFlow(today) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun get7DayHistoryFlow(): Flow<List<AppUsageEntity>> =
        dateTicker().flatMapLatest { appUsageDao.getSinceFlow(get7DaysAgoDateString()) }

    /** Emits today's date and re-emits when midnight passes, so flows follow the calendar. */
    private fun dateTicker(): Flow<String> =
        flow {
            while (true) {
                emit(getTodayDateString())
                delay(15_000L)
            }
        }.distinctUntilChanged()

    suspend fun getTodayUsedSeconds(packageName: String): Int =
        appUsageDao.getUsed(getTodayDateString(), packageName) ?: 0

    /** Adds [seconds] to this app's usage for today (atomic). */
    suspend fun addUsage(packageName: String, seconds: Int) {
        if (seconds <= 0) return
        val date = getTodayDateString()
        appUsageDao.ensureRow(AppUsageEntity(date = date, packageName = packageName))
        appUsageDao.addSeconds(date, packageName, seconds, System.currentTimeMillis())
    }

    // ── App config ───────────────────────────────────────────────────────────

    fun getAppConfigFlow(): Flow<AppConfigEntity> =
        appConfigDao.getConfigFlow().map { it ?: AppConfigEntity() }

    suspend fun getAppConfigDirect(): AppConfigEntity =
        appConfigDao.getConfigDirect() ?: AppConfigEntity().also { appConfigDao.upsertConfig(it) }

    suspend fun updateConfigDirect(config: AppConfigEntity) {
        appConfigDao.upsertConfig(config)
    }

    // ── Session logs (FR-7) ──────────────────────────────────────────────────

    suspend fun openSession(packageName: String, startTime: Long, declaredIntent: String): Long =
        sessionLogDao.insertSession(
            SessionLogEntity(
                packageName = packageName,
                startTime = startTime,
                endTime = startTime,
                durationSeconds = 0,
                declaredIntent = declaredIntent
            )
        )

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
