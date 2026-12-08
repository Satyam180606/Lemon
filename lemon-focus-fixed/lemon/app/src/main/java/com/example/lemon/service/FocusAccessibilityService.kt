package com.example.lemon.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.ui.FreezeOverlayActivity
import com.example.lemon.ui.PauseGateActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FocusAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: FocusRepository

    // Packages we care about
    private val targetApps = setOf(
        "com.instagram.android",
        "com.snapchat.android",
        "com.google.android.youtube"
    )

    // Packages whose events we completely ignore (keyboard, launcher, system UI, etc.)
    private val ignoredPackages = setOf(
        "com.android.systemui",
        "android",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.inputmethod",
        "com.miui.home",
        "com.android.launcher",
        "com.android.launcher3",
        "com.example.lemon"           // never intercept ourselves
    )

    // Simple debounce — only act once per 1 500 ms per package to avoid
    // hammering the home button on every scroll-generated content-change event.
    private var lastInterceptPkg: String = ""
    private var lastInterceptMs: Long = 0L
    private val DEBOUNCE_MS = 1_500L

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

        // Completely skip packages we never care about
        if (pkgName in ignoredPackages) return

        // ── Settings anti-bypass (FR-5.3) ─────────────────────────────────
        if (pkgName == "com.android.settings") {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                handleSettingsPackage()
            }
            return
        }

        // ── User left a monitored app — finalise the session ───────────────
        if (pkgName !in targetApps) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                finaliseActiveSessionIfNeeded()
            }
            return
        }

        // ── From here: pkgName is a monitored app ──────────────────────────

        // Update the monitoring service so the ticker knows which app is active
        ActiveSessionManager.onPackageForegrounded(pkgName)
        FocusMonitoringService.startService(this, pkgName)

        // ── Sub-feature blocking fires on CONTENT changes (every scroll) ───
        // Handle it inline here — no coroutine, no DB hit, must be fast.
        // This runs even during an active session; quota / gate checks are separate.
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            serviceScope.launch {
                val config = repository.getAppConfigDirect()
                if (config.subFeatureBlockingEnabled) {
                    val rootNode = rootInActiveWindow
                    if (SubFeatureDetector.isRestrictedSubFeature(pkgName, rootNode)) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                }
            }
            return
        }

        // ── Quota / gate checks only on WINDOW_STATE_CHANGED ─────────────
        // (i.e. the app was freshly foregrounded, not just scrolled)
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        // Debounce: same package within DEBOUNCE_MS → skip
        val now = System.currentTimeMillis()
        if (pkgName == lastInterceptPkg && now - lastInterceptMs < DEBOUNCE_MS) return
        lastInterceptPkg = pkgName
        lastInterceptMs = now

        serviceScope.launch {
            val config = repository.checkAndApplyCoolingOff()
            val todayUsage = repository.getTodayUsageDirect()

            // FR-6: Wind-Down lockout
            if (FocusRepository.isWindDownActive(
                    startTimeStr = config.windDownStartTime,
                    endTimeStr = config.windDownEndTime
                )
            ) {
                if (!ActiveSessionManager.isSessionActiveOrLaunchingFor(pkgName)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    FreezeOverlayActivity.launch(
                        this@FocusAccessibilityService,
                        pkgName,
                        FreezeOverlayActivity.REASON_WIND_DOWN
                    )
                }
                return@launch
            }

            // FR-2: Quota exhausted
            if (todayUsage.totalUsedSeconds >= config.dailyLimitSeconds) {
                if (!ActiveSessionManager.isSessionActiveOrLaunchingFor(pkgName)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    FreezeOverlayActivity.launch(
                        this@FocusAccessibilityService,
                        pkgName,
                        FreezeOverlayActivity.REASON_QUOTA_EXHAUSTED
                    )
                }
                return@launch
            }

            // FR-3: Pre-launch Pause Gate
            // Only fires if neither a session nor a pending launch is in flight.
            if (!ActiveSessionManager.isSessionActiveOrLaunchingFor(pkgName)) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                PauseGateActivity.launch(this@FocusAccessibilityService, pkgName)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Session lifecycle helpers
    // ─────────────────────────────────────────────────────────────────────

    private fun finaliseActiveSessionIfNeeded() {
        val dbId = ActiveSessionManager.activeSessionDbId
        if (dbId == -1L) {
            // No DB row yet — just clear the in-memory state
            ActiveSessionManager.clearSession()
            return
        }
        val endTime = System.currentTimeMillis()
        serviceScope.launch {
            repository.finaliseSession(dbId, endTime)
            ActiveSessionManager.clearSession()
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Settings anti-bypass (FR-5.3)
    // ─────────────────────────────────────────────────────────────────────

    private fun handleSettingsPackage() {
        serviceScope.launch {
            val config = repository.checkAndApplyCoolingOff()
            if (config.coolingOffEndTime > System.currentTimeMillis()) {
                val rootNode = rootInActiveWindow ?: return@launch
                if (mentionsLemon(rootNode)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    startActivity(
                        Intent(this@FocusAccessibilityService, FreezeOverlayActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            putExtra(FreezeOverlayActivity.EXTRA_REASON, FreezeOverlayActivity.REASON_COOLING_OFF)
                            putExtra(FreezeOverlayActivity.EXTRA_TARGET_PKG, "com.android.settings")
                        }
                    )
                }
            }
        }
    }

    private fun mentionsLemon(node: AccessibilityNodeInfo, depth: Int = 0): Boolean {
        if (depth > 12) return false
        if (node.text?.contains("Lemon", ignoreCase = true) == true) return true
        if (node.contentDescription?.contains("Lemon", ignoreCase = true) == true) return true
        for (i in 0 until node.childCount) {
            if (mentionsLemon(node.getChild(i) ?: continue, depth + 1)) return true
        }
        return false
    }

    override fun onInterrupt() = Unit
}
