package com.example.lemon.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.lemon.R
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity
import com.example.lemon.data.repository.FocusRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The monitoring engine. It needs only Usage Access and "Display over other apps" —
 * NO Accessibility service — so payment apps like Google Pay are left alone.
 */
class FocusMonitoringService : Service() {

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, t -> Log.e(TAG, "Unhandled error", t) }
    )
    private lateinit var repository: FocusRepository
    private lateinit var powerManager: PowerManager
    private lateinit var usageStats: UsageStatsManager
    private lateinit var audioManager: AudioManager
    private lateinit var freezeOverlay: FreezeOverlay
    private lateinit var gateOverlay: GateOverlay

    private val detector = ForegroundDetector()
    private var loopJob: Job? = null
    private var monitorJob: Job? = null
    private var budgetJob: Job? = null
    private var ignoredPackages: Set<String> = BASE_IGNORED_PACKAGES

    @Volatile private var focusRequest: AudioFocusRequest? = null
    @Volatile private var lastPromoteMs = 0L
    @Volatile private var screenOffSince = 0L

    companion object {
        private const val TAG = "LemonEngine"
        const val CHANNEL_ID = "lemon_focus_monitoring_channel"
        const val NOTIFICATION_ID = 1001
        private const val LOOP_INTERVAL_MS = 500L
        private const val PROMOTE_INTERVAL_MS = 2_000L
        private const val SCREEN_OFF_ENDS_SESSION_MS = 60_000L

        private val BASE_IGNORED_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.android.intentresolver",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller"
        )

        fun startService(context: Context) {
            val intent = Intent(context, FocusMonitoringService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = FocusRepository(this)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        usageStats = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        freezeOverlay = FreezeOverlay(this)
        gateOverlay = GateOverlay(this)
        ignoredPackages = BASE_IGNORED_PACKAGES + installedKeyboards()

        createNotificationChannel()
        if (!enterForeground()) {
            stopSelf()
            return
        }
        startEngine()
        observeBudgets()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        loopJob?.cancel()
        monitorJob?.cancel()
        budgetJob?.cancel()
        if (::freezeOverlay.isInitialized) freezeOverlay.hide()
        if (::gateOverlay.isInitialized) gateOverlay.hide()
        releaseAudioFocus()
        scope.cancel()
        super.onDestroy()
    }

    private fun enterForeground(): Boolean {
        val notification = buildNotification(emptyList())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Typed startForeground refused, retrying plain", e)
            try {
                startForeground(NOTIFICATION_ID, notification)
                true
            } catch (e2: Exception) {
                Log.e(TAG, "startForeground refused", e2)
                false
            }
        }
    }

    private fun startEngine() {
        monitorJob = scope.launch {
            repository.ensureDefaultApps()
            repository.getMonitoredAppsFlow().collect { apps ->
                ActiveSessionManager.monitoredPackages = apps.map { it.packageName }.toSet()
            }
        }
        loopJob = scope.launch {
            val accumulator = TickAccumulator()
            while (isActive) {
                try {
                    loopOnce(accumulator)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "loop failed", e)
                }
                delay(LOOP_INTERVAL_MS)
            }
        }
    }

    private suspend fun loopOnce(accumulator: TickAccumulator) {
        val now = SystemClock.elapsedRealtime()
        val screenOn = powerManager.isInteractive

        if (now - lastPromoteMs > PROMOTE_INTERVAL_MS) {
            lastPromoteMs = now
            repository.applyElapsedCoolingOffs()
        }

        if (screenOn) {
            screenOffSince = 0L
        } else if (screenOffSince == 0L) {
            screenOffSince = now
        } else if (now - screenOffSince > SCREEN_OFF_ENDS_SESSION_MS) {
            endSession()
        }

        val front = detector.poll(usageStats, System.currentTimeMillis(), ignoredPackages)
        if (front != null && front != ActiveSessionManager.foregroundPackage) {
            onForegroundChanged(front)
        }

        val target = ActiveSessionManager.foregroundPackage
            ?.takeIf { ActiveSessionManager.isMonitored(it) }
        val counting = screenOn && target != null && ActiveSessionManager.hasSessionFor(target)

        val seconds = accumulator.consume(now, counting)
        if (seconds > 0 && target != null) {
            repository.addUsage(target, seconds)
        }

        if (screenOn && target != null) enforce(target)
    }

    private fun onForegroundChanged(pkg: String) {
        ActiveSessionManager.foregroundPackage = pkg

        val covered = freezeOverlay.shownFor ?: gateOverlay.shownFor
        if (covered != null && pkg != covered && pkg != packageName) {
            hideFreeze()
            gateOverlay.hide()
        }

        val sessionPkg = ActiveSessionManager.sessionPackage
        if (ActiveSessionManager.isMonitored(pkg)) {
            if (sessionPkg != null && sessionPkg != pkg) endSession()
        } else if (pkg != packageName) {
            endSession()
        }
    }

    private suspend fun enforce(pkg: String) {
        val app = repository.getMonitoredApp(pkg) ?: return
        val config = repository.getAppConfigDirect()
        val used = repository.getTodayUsedSeconds(pkg)

        val windDown = FocusRepository.isWindDownActive(
            enabled = config.windDownEnabled,
            startTimeStr = config.windDownStartTime,
            endTimeStr = config.windDownEndTime
        )

        when {
            windDown -> showFreeze(app, config, FreezeOverlay.REASON_WIND_DOWN)
            used >= app.dailyLimitSeconds -> showFreeze(app, config, FreezeOverlay.REASON_LIMIT)
            else -> {
                if (freezeOverlay.shownFor == pkg) hideFreeze()
                if (ActiveSessionManager.hasSessionFor(pkg)) {
                    if (gateOverlay.shownFor == pkg) gateOverlay.hide()
                } else {
                    showGate(app, config, used)
                }
            }
        }
    }

    private fun showGate(app: MonitoredAppEntity, config: AppConfigEntity, usedSeconds: Int) {
        if (gateOverlay.shownFor == app.packageName) return
        gateOverlay.show(
            packageName = app.packageName,
            content = GateOverlay.Content(
                appName = app.label,
                emoji = emojiFor(app.packageName),
                remainingSeconds = (app.dailyLimitSeconds - usedSeconds).coerceAtLeast(0),
                durationSeconds = config.pauseGateDurationSeconds
            ),
            onProceed = { declaredIntent -> proceed(app.packageName, declaredIntent) },
            onCancel = {
                goHome()
                gateOverlay.hide()
            },
            onFailure = { goHome() }
        )
    }

    private fun proceed(pkg: String, declaredIntent: String) {
        val startTime = System.currentTimeMillis()
        ActiveSessionManager.beginSession(pkg)
        gateOverlay.hide()
        scope.launch {
            val dbId = repository.openSession(pkg, startTime, declaredIntent)
            if (!ActiveSessionManager.attachDbId(pkg, dbId)) {
                repository.finaliseSession(dbId, System.currentTimeMillis())
            }
        }
    }

    private fun showFreeze(app: MonitoredAppEntity, config: AppConfigEntity, reason: String) {
        endSession()
        gateOverlay.hide()

        val content = if (reason == FreezeOverlay.REASON_WIND_DOWN) {
            FreezeOverlay.Content(
                emoji = "🌙",
                title = "Wind-Down Mode",
                message = "It's past ${config.windDownStartTime}. ${app.label} is locked until " +
                    "${config.windDownEndTime}.\nPut the phone down and get some rest. 🛌",
                countdownLabel = "Unlocks at ${config.windDownEndTime} in",
                unlockAtMs = FocusRepository.nextTimeMillis(config.windDownEndTime),
                holdSeconds = config.freezeGateDurationSeconds
            )
        } else {
            FreezeOverlay.Content(
                emoji = "🍋",
                title = "${app.label} is on freeze",
                message = "You've used your ${app.dailyLimitSeconds / 60}-minute limit on ${app.label} " +
                    "for today.\nTake a break — touch some grass. 🌿",
                countdownLabel = "Unlocks at midnight in",
                unlockAtMs = FocusRepository.nextMidnightMillis(),
                holdSeconds = config.freezeGateDurationSeconds
            )
        }

        holdAudioFocus()
        freezeOverlay.show(
            packageName = app.packageName,
            reason = reason,
            content = content,
            onGoHome = {
                goHome()
                hideFreeze()
            },
            onFailure = {
                releaseAudioFocus()
                goHome()
            }
        )
    }

    private fun hideFreeze() {
        freezeOverlay.hide()
        releaseAudioFocus()
    }

    private fun endSession() {
        val dbId = ActiveSessionManager.endSession()
        if (dbId != -1L) {
            scope.launch { repository.finaliseSession(dbId, System.currentTimeMillis()) }
        }
    }

    private fun goHome() {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    private fun holdAudioFocus() {
        if (focusRequest != null) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { }
            .build()
        focusRequest = request
        runCatching { audioManager.requestAudioFocus(request) }
    }

    private fun releaseAudioFocus() {
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    private fun emojiFor(pkg: String): String = when (pkg) {
        "com.instagram.android" -> "📸"
        "com.snapchat.android" -> "👻"
        "com.google.android.youtube" -> "▶️"
        else -> "📱"
    }

    private fun installedKeyboards(): Set<String> = try {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .inputMethodList.map { it.packageName }.toSet()
    } catch (e: Exception) {
        emptySet()
    }

    private fun observeBudgets() {
        budgetJob = scope.launch {
            combine(repository.getMonitoredAppsFlow(), repository.getTodayUsageFlow()) { apps, usage ->
                val used = usage.associate { it.packageName to it.usedSeconds }
                apps.map { app ->
                    val left = (app.dailyLimitSeconds - (used[app.packageName] ?: 0)).coerceAtLeast(0)
                    if (left > 0) "${app.label}: %d:%02d left".format(left / 60, left % 60)
                    else "${app.label}: frozen until midnight"
                }
            }
                .distinctUntilChanged()
                .collect { lines -> updateNotification(lines) }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lemon",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows how much time is left for each monitored app"
                setShowBadge(false)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun updateNotification(lines: List<String>) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, buildNotification(lines))
    }

    private fun buildNotification(lines: List<String>): Notification {
        val summary = if (lines.isEmpty()) "Starting…" else lines.joinToString(" · ")

        val pi = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🍋 Lemon")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n").ifEmpty { summary }))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
