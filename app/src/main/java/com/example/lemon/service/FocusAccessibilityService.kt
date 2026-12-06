package com.example.lemon.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.ui.LockOverlayActivity
import com.example.lemon.ui.PauseGateActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FocusAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: FocusRepository

    override fun onCreate() {
        super.onCreate()
        repository = FocusRepository(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val pkgName = event.packageName?.toString() ?: return

        // 1. Settings Anti-Bypass Check (FR-5.3)
        if (pkgName == "com.android.settings") {
            handleSettingsPackage()
            return
        }

        // 2. Monitored Target Apps Check (FR-1)
        val targetApps = setOf(
            "com.instagram.android",
            "com.snapchat.android",
            "com.google.android.youtube"
        )

        if (!targetApps.contains(pkgName)) {
            return
        }

        ActiveSessionManager.onPackageForegrounded(pkgName)

        // Ensure background monitoring service is active
        FocusMonitoringService.startService(this, pkgName)

        // Coroutine check for Wind-Down, Quota, Pause Gate, Sub-Feature Blocking
        serviceScope.launch {
            val config = repository.checkAndApplyCoolingOff()
            val todayUsage = repository.getTodayUsageDirect()

            // Check Wind-Down Mode (FR-6)
            val isWindDown = FocusRepository.isWindDownActive(
                startTimeStr = config.windDownStartTime,
                endTimeStr = config.windDownEndTime
            )

            if (isWindDown) {
                // Wind-Down Active: Kick to Home & launch Lock Overlay within 300 ms
                performGlobalAction(GLOBAL_ACTION_HOME)
                LockOverlayActivity.launch(this@FocusAccessibilityService, LockOverlayActivity.REASON_WIND_DOWN)
                return@launch
            }

            // Check Daily Budget Quota (FR-2)
            if (todayUsage.totalUsedSeconds >= config.dailyLimitSeconds) {
                // Quota Exhausted: Kick to Home & launch Lock Overlay within 300 ms
                performGlobalAction(GLOBAL_ACTION_HOME)
                LockOverlayActivity.launch(this@FocusAccessibilityService, LockOverlayActivity.REASON_QUOTA_EXHAUSTED)
                return@launch
            }

            // Check Pre-Launch Pause Gate (FR-3)
            if (!ActiveSessionManager.isSessionActiveFor(pkgName)) {
                // Navigation intercepted: Redirect to Home & launch Pause Gate Activity
                performGlobalAction(GLOBAL_ACTION_HOME)
                PauseGateActivity.launch(this@FocusAccessibilityService, pkgName)
                return@launch
            }

            // Check Granular Sub-Feature Blocking (FR-4)
            if (config.subFeatureBlockingEnabled) {
                val rootNode = rootInActiveWindow
                if (SubFeatureDetector.isRestrictedSubFeature(pkgName, rootNode)) {
                    // Restricted sub-feature (Shorts, Reels, Spotlight) detected: Back within 200 ms
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    private fun handleSettingsPackage() {
        serviceScope.launch {
            val config = repository.checkAndApplyCoolingOff()
            if (config.coolingOffEndTime > System.currentTimeMillis()) {
                // Cooling-Off is currently active! Notify user when attempting to bypass via Settings
                val rootNode = rootInActiveWindow
                if (rootNode != null && isLemonMentionedInNode(rootNode)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    // Reroute back to app / notification
                    val intent = Intent(this@FocusAccessibilityService, LockOverlayActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        putExtra(LockOverlayActivity.EXTRA_REASON, LockOverlayActivity.REASON_COOLING_OFF)
                    }
                    startActivity(intent)
                }
            }
        }
    }

    private fun isLemonMentionedInNode(node: android.view.accessibility.AccessibilityNodeInfo): Boolean {
        val text = node.text?.toString() ?: ""
        val contentDesc = node.contentDescription?.toString() ?: ""
        if (text.contains("Lemon", ignoreCase = true) || contentDesc.contains("Lemon", ignoreCase = true)) {
            return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (isLemonMentionedInNode(child)) return true
        }
        return false
    }

    override fun onInterrupt() {
        // Accessibility service interrupted
    }
}
