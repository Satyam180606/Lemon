package com.example.lemon.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.lemon.R
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.ui.FreezeOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusMonitoringService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: FocusRepository
    private lateinit var powerManager: PowerManager
    private var lastNotifiedRemaining = -1

    companion object {
        const val CHANNEL_ID = "lemon_focus_monitoring_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_ACTIVE_PKG = "extra_active_pkg"

        fun startService(context: Context, activePkg: String? = null) {
            val intent = Intent(context, FocusMonitoringService::class.java).apply {
                activePkg?.let { putExtra(EXTRA_ACTIVE_PKG, it) }
            }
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
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(1800))
        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra(EXTRA_ACTIVE_PKG)?.takeIf { it.isNotEmpty() }?.let {
            ActiveSessionManager.onPackageForegrounded(it)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun startMonitoringLoop() {
        serviceScope.launch {
            val targetApps = setOf(
                "com.instagram.android",
                "com.snapchat.android",
                "com.google.android.youtube"
            )

            while (isActive) {
                val isScreenOn = powerManager.isInteractive
                val activePkg = ActiveSessionManager.activePackage
                val monitoredActive = isScreenOn && activePkg != null && activePkg in targetApps

                // Increment shared pool once per second while app is in foreground
                if (monitoredActive) {
                    repository.incrementUsage(activePkg!!)
                }

                // Always check cooling-off — promotes pending limit when it elapses
                val config = repository.checkAndApplyCoolingOff()
                val todayUsage = repository.getTodayUsageDirect()
                val remaining = (config.dailyLimitSeconds - todayUsage.totalUsedSeconds).coerceAtLeast(0)

                // Push the freeze overlay mid-session when quota runs out
                // (accessibility events don't fire during passive video playback)
                if (monitoredActive) {
                    val isWindDown = FocusRepository.isWindDownActive(
                        startTimeStr = config.windDownStartTime,
                        endTimeStr = config.windDownEndTime
                    )
                    if (isWindDown || remaining <= 0) {
                        // Finalise the session before showing the overlay
                        val dbId = ActiveSessionManager.activeSessionDbId
                        if (dbId != -1L) {
                            repository.finaliseSession(dbId, System.currentTimeMillis())
                        }
                        ActiveSessionManager.clearSession()

                        FreezeOverlayActivity.launch(
                            this@FocusMonitoringService,
                            activePkg!!,
                            if (isWindDown) FreezeOverlayActivity.REASON_WIND_DOWN
                            else FreezeOverlayActivity.REASON_QUOTA_EXHAUSTED
                        )
                    }
                }

                // Update notification only when value changed (avoids constant redraws)
                if (remaining != lastNotifiedRemaining) {
                    lastNotifiedRemaining = remaining
                    updateNotification(remaining)
                }

                delay(1000L)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Notification helpers
    // ─────────────────────────────────────────────────────────────────────

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lemon Focus",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Displays remaining daily social media budget"
                setShowBadge(false)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun updateNotification(remainingSeconds: Int) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, buildNotification(remainingSeconds))
    }

    private fun buildNotification(remainingSeconds: Int): Notification {
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val body = if (remainingSeconds > 0)
            "%d:%02d remaining today".format(mins, secs)
        else
            "Daily limit hit. Apps locked until midnight."

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pi = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🍋 Lemon Focus")
            .setContentText(body)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
