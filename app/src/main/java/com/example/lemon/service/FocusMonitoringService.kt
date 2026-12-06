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

    companion object {
        const val CHANNEL_ID = "lemon_focus_monitoring_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_ACTIVE_PKG = "extra_active_pkg"

        fun startService(context: Context, activePkg: String? = null) {
            val intent = Intent(context, FocusMonitoringService::class.java).apply {
                putExtra(EXTRA_ACTIVE_PKG, activePkg)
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
        startForeground(NOTIFICATION_ID, buildNotification(1800, 0))
        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pkg = intent?.getStringExtra(EXTRA_ACTIVE_PKG)
        if (!pkg.isNullOrEmpty()) {
            ActiveSessionManager.onPackageForegrounded(pkg)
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
            while (isActive) {
                val isScreenOn = powerManager.isInteractive
                val activePkg = ActiveSessionManager.activePackage
                val targetApps = setOf(
                    "com.instagram.android",
                    "com.snapchat.android",
                    "com.google.android.youtube"
                )

                if (isScreenOn && activePkg != null && targetApps.contains(activePkg)) {
                    // Increment 1-second usage synchronously in Room (FR-1.2, FR-1.3)
                    repository.incrementUsage(activePkg)
                }

                val config = repository.getAppConfigDirect()
                val todayUsage = repository.getTodayUsageDirect()
                val remainingSeconds = (config.dailyLimitSeconds - todayUsage.totalUsedSeconds).coerceAtLeast(0)

                updateNotification(config.dailyLimitSeconds, remainingSeconds)

                delay(1000L) // 1 Hz ticker loop
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lemon Focus Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing notification displaying remaining daily budget"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(limitSeconds: Int, remainingSeconds: Int) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildNotification(limitSeconds, remainingSeconds))
    }

    private fun buildNotification(limitSeconds: Int, remainingSeconds: Int): Notification {
        val remainingMins = remainingSeconds / 60
        val remainingSecsRem = remainingSeconds % 60
        val contentText = if (remainingSeconds > 0) {
            "Remaining budget: %d mins %02d secs today".format(remainingMins, remainingSecsRem)
        } else {
            "Daily limit reached. Monitored apps locked."
        }

        // Open App on click
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Lemon Focus Active")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
