package com.example.lemon.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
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

    @Volatile
    private var lastInterceptTimeMs: Long = 0L

    private companion object {
        const val INTERCEPT_DEBOUNCE_MS = 800L
        const val SETTINGS_MAX_DEPTH = 15
        val TRANSIENT_SYSTEM_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.google.android.inputmethod.latin"
        )
    }

    override fun onCreate() {
        super.onCreate()
        repository = FocusRepository(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkgName = event.packageName?.toString() ?: return

        // Settings anti-bypass check (FR-5.3)
        if (pkgName == "com.android.settings") {
            finaliseActiveSessionIfNeeded()
            handleSettingsPackage()
            return
        }

        // User switched away from a monitored app to another window (launcher, browser, Lemon, etc.)
        if (pkgName !in ActiveSessionManager.TARGET_APPS) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                pkgName !in TRANSIENT_SYSTEM_PACKAGES
            ) {
                finaliseActiveSessionIfNeeded()
            }
            return
        }

        serviceScope.launch {
            val config = repository.checkAndApplyCoolingOff()
            val todayUsage = repository.getTodayUsageDirect()

            // FR-6: Wind-Down Mode
            if (FocusRepository.isWindDownActive(
                    startTimeStr = config.windDownStartTime,
                    endTimeStr = config.windDownEndTime
                )
            ) {
                finaliseActiveSessionIfNeeded()
                launchLockDebounced(LockOverlayActivity.REASON_WIND_DOWN)
                return@launch
            }

            // FR-2: Daily shared quota exhausted
            if (todayUsage.totalUsedSeconds >= config.dailyLimitSeconds) {
                finaliseActiveSessionIfNeeded()
                launchLockDebounced(LockOverlayActivity.REASON_QUOTA_EXHAUSTED)
                return@launch
            }

            // FR-3: Pre-launch Pause Gate — fires when no session is active for this app
            if (!ActiveSessionManager.isSessionActiveFor(pkgName)) {
                ActiveSessionManager.onNonTargetForegrounded()
                launchPauseGateDebounced(pkgName)
                return@launch
            }

            // App is unlocked and actively foregrounded; start usage accounting
            ActiveSessionManager.onPackageForegrounded(pkgName)
            FocusMonitoringService.startService(this@FocusAccessibilityService, pkgName)

            // FR-4: Sub-feature blocking (Shorts, Reels, Spotlight)
            if (config.subFeatureBlockingEnabled) {
                val rootNode = rootInActiveWindow
                if (SubFeatureDetector.isRestrictedSubFeature(pkgName, rootNode)) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    private fun canLaunchOverlay(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastInterceptTimeMs < INTERCEPT_DEBOUNCE_MS) return false
        lastInterceptTimeMs = now
        return true
    }

    private fun launchLockDebounced(reason: String) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        if (canLaunchOverlay()) {
            LockOverlayActivity.launch(this, reason)
        }
    }

    private fun launchPauseGateDebounced(targetPkg: String) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        if (canLaunchOverlay()) {
            PauseGateActivity.launch(this, targetPkg)
        }
    }

    private fun finaliseActiveSessionIfNeeded() {
        val dbId = ActiveSessionManager.consumeSessionForFinalisation()
        if (dbId == -1L) return

        val endTime = System.currentTimeMillis()
        serviceScope.launch {
            repository.finaliseSession(dbId, endTime)
        }
    }

    private fun handleSettingsPackage() {
        serviceScope.launch {
            val config = repository.checkAndApplyCoolingOff()
            if (config.coolingOffEndTime > System.currentTimeMillis()) {
                val rootNode = rootInActiveWindow ?: return@launch
                if (mentionsLemon(rootNode)) {
                    launchLockDebounced(LockOverlayActivity.REASON_COOLING_OFF)
                }
            }
        }
    }

    private fun mentionsLemon(node: AccessibilityNodeInfo, depth: Int = 0): Boolean {
        if (depth > SETTINGS_MAX_DEPTH) return false
        if (node.text?.contains("Lemon", ignoreCase = true) == true) return true
        if (node.contentDescription?.contains("Lemon", ignoreCase = true) == true) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (mentionsLemon(child, depth + 1)) return true
        }
        return false
    }

    override fun onInterrupt() = Unit
}
