package com.example.lemon.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.ui.PauseGateActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/**
 * The core engine. It owns the usage tick loop itself, so counting never depends on a
 * second service surviving.
 *
 *  - Every monitored app has its OWN daily limit and its own usage counter.
 *  - Opening a monitored app shows the Pause Gate (the "why are you opening this?" screen).
 *  - After the gate the user can use that app freely until ITS limit is reached.
 *  - At that moment a black freeze overlay is drawn over that very app.
 */
@Suppress("DEPRECATION")
class FocusAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, t -> Log.e(TAG, "Unhandled error", t) }
    )
    private lateinit var repository: FocusRepository
    private lateinit var powerManager: PowerManager
    private lateinit var overlay: FreezeOverlay

    private var tickJob: Job? = null
    private var monitorJob: Job? = null

    @Volatile private var ignoredPackages: Set<String> = BASE_IGNORED_PACKAGES

    private val lastGateMs = AtomicLong(-10_000L)
    @Volatile private var lastBackMs = 0L
    @Volatile private var lastContentCheckMs = 0L
    @Volatile private var lastPromoteMs = 0L
    @Volatile private var consecutiveBlocks = 0

    private companion object {
        const val TAG = "LemonA11y"
        const val SETTINGS_PKG = "com.android.settings"
        const val TICK_INTERVAL_MS = 500L
        const val GATE_DEBOUNCE_MS = 1_500L
        const val CONTENT_CHECK_INTERVAL_MS = 250L
        const val BACK_INTERVAL_MS = 1_200L
        const val PROMOTE_INTERVAL_MS = 2_000L
        const val MAX_CONSECUTIVE_BLOCKS = 3

        val BASE_IGNORED_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.android.intentresolver",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.google.android.inputmethod.latin",
            "com.samsung.android.honeyboard",
            "com.samsung.android.inputmethod"
        )
    }

    override fun onCreate() {
        super.onCreate()
        repository = FocusRepository(this)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (::overlay.isInitialized) overlay.hide()
        overlay = FreezeOverlay(this)
        ignoredPackages = BASE_IGNORED_PACKAGES + installedKeyboards()

        // Keep the in-memory list of monitored apps in sync with the database.
        monitorJob?.cancel()
        monitorJob = scope.launch {
            repository.ensureDefaultApps()
            repository.getMonitoredAppsFlow().collect { apps ->
                ActiveSessionManager.monitoredPackages = apps.map { it.packageName }.toSet()
            }
        }

        startTickLoop()
        runCatching { FocusMonitoringService.startService(this) }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        tickJob?.cancel()
        monitorJob?.cancel()
        if (::overlay.isInitialized) overlay.hide()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        monitorJob?.cancel()
        if (::overlay.isInitialized) overlay.hide()
        scope.cancel()
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    // ─────────────────────────────────────────────────────────────────────
    // Events
    // ─────────────────────────────────────────────────────────────────────

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignoredPackages) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> onWindowChanged(pkg)
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ->
                if (ActiveSessionManager.isMonitored(pkg)) maybeBlockSubFeature(pkg)
        }
    }

    private fun onWindowChanged(pkg: String) {
        ActiveSessionManager.foregroundPackage = pkg

        // The freeze overlay only lives while the blocked app (or Settings) stays in front.
        val coveredPkg = overlay.shownFor
        if (coveredPkg != null && pkg != coveredPkg && pkg != packageName) overlay.hide()

        if (ActiveSessionManager.isMonitored(pkg)) {
            val current = ActiveSessionManager.sessionPackage
            if (current != null && current != pkg) endSession()
            scope.launch { enforce(pkg) }
        } else if (pkg != packageName) {
            endSession()
            if (pkg == SETTINGS_PKG) handleSettings()
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Tick loop — the countdown
    // ─────────────────────────────────────────────────────────────────────

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            val accumulator = TickAccumulator()
            while (isActive) {
                try {
                    tickOnce(accumulator)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "tick failed", e)
                }
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    private suspend fun tickOnce(accumulator: TickAccumulator) {
        val screenOn = powerManager.isInteractive

        val nowReal = SystemClock.elapsedRealtime()
        if (nowReal - lastPromoteMs > PROMOTE_INTERVAL_MS) {
            lastPromoteMs = nowReal
            repository.applyElapsedCoolingOffs()
        }

        if (screenOn) {
            val live = livePackage()
            if (live != null && live != ActiveSessionManager.foregroundPackage) {
                onWindowChanged(live)
            }
        }

        val target = ActiveSessionManager.foregroundPackage
            ?.takeIf { ActiveSessionManager.isMonitored(it) }
        val counting = screenOn && target != null && ActiveSessionManager.hasSessionFor(target)

        val seconds = accumulator.consume(SystemClock.elapsedRealtime(), counting)
        if (seconds > 0 && target != null) {
            repository.addUsage(target, seconds)
        }

        if (screenOn && target != null) enforce(target)
    }

    private fun livePackage(): String? {
        val root = try {
            rootInActiveWindow
        } catch (e: Exception) {
            null
        } ?: return null
        val pkg = root.packageName?.toString()
        root.recycle()
        return pkg?.takeIf { it !in ignoredPackages }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Enforcement
    // ─────────────────────────────────────────────────────────────────────

    private suspend fun enforce(pkg: String) {
        val app = repository.getMonitoredApp(pkg) ?: return
        val config = repository.getAppConfigDirect()
        val used = repository.getTodayUsedSeconds(pkg)

        val windDown = FocusRepository.isWindDownActive(
            enabled = config.windDownEnabled,
            startTimeStr = config.windDownStartTime,
            endTimeStr = config.windDownEndTime
        )
        val limitReached = used >= app.dailyLimitSeconds

        when {
            windDown -> showFreeze(app, config, FreezeOverlay.REASON_WIND_DOWN)
            limitReached -> showFreeze(app, config, FreezeOverlay.REASON_LIMIT)
            else -> {
                if (overlay.shownFor == pkg) overlay.hide()
                if (!ActiveSessionManager.hasSessionFor(pkg) && !ActiveSessionManager.gateVisible) {
                    showGate(pkg)
                }
            }
        }
    }

    private fun showFreeze(app: MonitoredAppEntity, config: AppConfigEntity, reason: String) {
        endSession()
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
        overlay.show(
            packageName = app.packageName,
            reason = reason,
            content = content,
            onGoHome = { goHomeAndHideOverlay() },
            onFailure = { performGlobalAction(GLOBAL_ACTION_HOME) }
        )
    }

    private fun goHomeAndHideOverlay() {
        performGlobalAction(GLOBAL_ACTION_HOME)
        overlay.hide()
    }

    private fun showGate(pkg: String) {
        if (!passes(lastGateMs, GATE_DEBOUNCE_MS)) return
        PauseGateActivity.launch(this, pkg)
    }

    private fun endSession() {
        val dbId = ActiveSessionManager.endSession()
        if (dbId != -1L) {
            scope.launch { repository.finaliseSession(dbId, System.currentTimeMillis()) }
        }
    }

    private fun passes(last: AtomicLong, gapMs: Long): Boolean {
        val now = SystemClock.elapsedRealtime()
        val prev = last.get()
        return now - prev >= gapMs && last.compareAndSet(prev, now)
    }

    // ─────────────────────────────────────────────────────────────────────
    // Sub-feature blocking (Reels / Shorts / Spotlight)
    // ─────────────────────────────────────────────────────────────────────

    private fun maybeBlockSubFeature(pkg: String) {
        if (!ActiveSessionManager.hasSessionFor(pkg)) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastContentCheckMs < CONTENT_CHECK_INTERVAL_MS) return
        lastContentCheckMs = now

        scope.launch {
            val config = repository.getAppConfigDirect()
            if (!config.subFeatureBlockingEnabled) return@launch

            val root = rootInActiveWindow ?: return@launch
            val inFeed = try {
                root.packageName?.toString() == pkg &&
                    SubFeatureDetector.isRestrictedSubFeature(pkg, root)
            } finally {
                root.recycle()
            }

            if (!inFeed) {
                consecutiveBlocks = 0
                return@launch
            }
            val t = SystemClock.elapsedRealtime()
            if (consecutiveBlocks < MAX_CONSECUTIVE_BLOCKS && t - lastBackMs > BACK_INTERVAL_MS) {
                lastBackMs = t
                consecutiveBlocks++
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Settings anti-bypass (FR-5.3)
    // ─────────────────────────────────────────────────────────────────────

    private fun handleSettings() {
        scope.launch {
            repository.applyElapsedCoolingOffs()
            val until = repository.latestCoolingOffEnd()
            if (until <= System.currentTimeMillis()) return@launch

            val root = rootInActiveWindow ?: return@launch
            val mentions = try {
                mentionsLemon(root, 0)
            } finally {
                root.recycle()
            }
            if (!mentions) return@launch

            val config = repository.getAppConfigDirect()
            overlay.show(
                packageName = SETTINGS_PKG,
                reason = FreezeOverlay.REASON_COOLING_OFF,
                content = FreezeOverlay.Content(
                    emoji = "⏳",
                    title = "Cooling-Off Active",
                    message = "You asked for a rules change.\nSit with the urge for a few minutes — it usually passes.",
                    countdownLabel = "Change applies in",
                    unlockAtMs = until,
                    holdSeconds = config.freezeGateDurationSeconds
                ),
                onGoHome = { goHomeAndHideOverlay() },
                onFailure = { performGlobalAction(GLOBAL_ACTION_HOME) }
            )
        }
    }

    private fun mentionsLemon(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 12) return false
        if (node.text?.contains("Lemon", ignoreCase = true) == true) return true
        if (node.contentDescription?.contains("Lemon", ignoreCase = true) == true) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (mentionsLemon(child, depth + 1)) return true
        }
        return false
    }

    private fun installedKeyboards(): Set<String> = try {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .inputMethodList.map { it.packageName }.toSet()
    } catch (e: Exception) {
        emptySet()
    }
}
