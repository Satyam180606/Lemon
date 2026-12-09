package com.example.lemon.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.ui.FreezeOverlayActivity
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
 * second service surviving or being allowed to start in the background.
 */
@Suppress("DEPRECATION")
class FocusAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, t -> Log.e(TAG, "Unhandled error", t) }
    )
    private lateinit var repository: FocusRepository
    private lateinit var powerManager: PowerManager

    private var tickJob: Job? = null

    @Volatile private var ignoredPackages: Set<String> = BASE_IGNORED_PACKAGES

    private val lastGateMs = AtomicLong(-10_000L)
    private val lastFreezeMs = AtomicLong(-10_000L)
    @Volatile private var lastBackMs = 0L
    @Volatile private var lastContentCheckMs = 0L
    @Volatile private var consecutiveBlocks = 0

    private companion object {
        const val TAG = "LemonA11y"
        const val SETTINGS_PKG = "com.android.settings"
        const val SETTINGS_MAX_DEPTH = 15
        const val TICK_INTERVAL_MS = 500L
        const val GATE_DEBOUNCE_MS = 1_500L
        const val FREEZE_DEBOUNCE_MS = 2_000L
        const val CONTENT_CHECK_INTERVAL_MS = 250L
        const val BACK_INTERVAL_MS = 1_200L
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
        ignoredPackages = BASE_IGNORED_PACKAGES + installedKeyboards()
        startTickLoop()
        runCatching { FocusMonitoringService.startService(this) }
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        tickJob?.cancel()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tickJob?.cancel()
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
                if (pkg in ActiveSessionManager.TARGET_APPS) maybeBlockSubFeature(pkg)
        }
    }

    private fun onWindowChanged(pkg: String) {
        ActiveSessionManager.onPackageForegrounded(pkg)

        if (pkg in ActiveSessionManager.TARGET_APPS) {
            val current = ActiveSessionManager.activeSessionPackage
            if (current != null && current != pkg) endSession()
            scope.launch { enforce(pkg) }
        } else if (pkg != packageName) {
            if (ActiveSessionManager.shouldFinaliseOnNonTarget()) {
                endSession()
            }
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

        if (screenOn) {
            val live = livePackage()
            if (live != null && live != ActiveSessionManager.activePackage) {
                onWindowChanged(live)
            }
        }

        val config = repository.checkAndApplyCoolingOff()
        val target = ActiveSessionManager.activePackage
            ?.takeIf { it in ActiveSessionManager.TARGET_APPS && FocusRepository.isPackageMonitored(it, config) }

        val counting = screenOn && target != null && ActiveSessionManager.isSessionActiveOrLaunchingFor(target)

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
        val config = repository.checkAndApplyCoolingOff()
        if (!FocusRepository.isPackageMonitored(pkg, config)) return

        val usage = repository.getTodayUsageDirect()

        val windDown = FocusRepository.isWindDownActive(
            startTimeStr = config.windDownStartTime,
            endTimeStr = config.windDownEndTime
        )
        val exhausted = usage.totalUsedSeconds >= config.dailyLimitSeconds

        when {
            windDown -> freeze(FreezeOverlayActivity.REASON_WIND_DOWN)
            exhausted -> freeze(FreezeOverlayActivity.REASON_QUOTA_EXHAUSTED)
            !ActiveSessionManager.isSessionActiveOrLaunchingFor(pkg) ->
                showGate(pkg)
        }
    }

    private fun freeze(reason: String) {
        if (!passes(lastFreezeMs, FREEZE_DEBOUNCE_MS)) return
        endSession()
        FreezeOverlayActivity.launch(this, reason)
    }

    private fun showGate(pkg: String) {
        if (!passes(lastGateMs, GATE_DEBOUNCE_MS)) return
        PauseGateActivity.launch(this, pkg)
    }

    private fun endSession() {
        val dbId = ActiveSessionManager.consumeSessionForFinalisation()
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
        if (!ActiveSessionManager.isSessionActiveOrLaunchingFor(pkg)) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastContentCheckMs < CONTENT_CHECK_INTERVAL_MS) return
        lastContentCheckMs = now

        scope.launch {
            val config = repository.getAppConfigDirect()
            if (!config.subFeatureBlockingEnabled || !FocusRepository.isPackageMonitored(pkg, config)) return@launch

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
            val config = repository.checkAndApplyCoolingOff()
            if (config.coolingOffEndTime <= System.currentTimeMillis()) return@launch
            val root = rootInActiveWindow ?: return@launch
            val mentions = try {
                mentionsLemon(root, 0)
            } finally {
                root.recycle()
            }
            if (mentions && passes(lastFreezeMs, FREEZE_DEBOUNCE_MS)) {
                FreezeOverlayActivity.launch(
                    this@FocusAccessibilityService,
                    FreezeOverlayActivity.REASON_COOLING_OFF
                )
            }
        }
    }

    private fun mentionsLemon(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > SETTINGS_MAX_DEPTH) return false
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
