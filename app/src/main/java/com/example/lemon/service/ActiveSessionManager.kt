package com.example.lemon.service

/**
 * In-memory singleton tracking the currently active or launching monitored app session.
 * Includes a 15-second grace period so system popups, permissions, autofill, photo pickers,
 * and share intents do not kill active sessions.
 */
object ActiveSessionManager {

    val TARGET_APPS = setOf(
        "com.instagram.android",
        "com.snapchat.android",
        "com.google.android.youtube"
    )

    private const val SESSION_GRACE_PERIOD_MS = 15_000L

    @Volatile var activePackage: String? = null
        private set

    @Volatile var activeSessionPackage: String? = null
        private set

    @Volatile var activeSessionStartTime: Long = 0L
        private set

    @Volatile var activeSessionIntent: String = "Quick check"
        private set

    @Volatile var activeSessionDbId: Long = -1L
        private set

    @Volatile private var launchingPackage: String? = null
    @Volatile private var launchingTimestamp: Long = 0L
    @Volatile private var lastSeenMonitoredTimeMs: Long = 0L

    @Synchronized
    fun markLaunching(packageName: String) {
        launchingPackage = packageName
        launchingTimestamp = System.currentTimeMillis()
    }

    @Synchronized
    fun onPackageForegrounded(packageName: String) {
        activePackage = packageName
        if (packageName in TARGET_APPS) {
            lastSeenMonitoredTimeMs = System.currentTimeMillis()
        }
    }

    @Synchronized
    fun onNonTargetForegrounded() {
        activePackage = null
    }

    @Synchronized
    fun startSession(packageName: String, intentCategory: String, dbRowId: Long = -1L) {
        activePackage = packageName
        activeSessionPackage = packageName
        activeSessionStartTime = System.currentTimeMillis()
        activeSessionIntent = intentCategory
        activeSessionDbId = dbRowId
        lastSeenMonitoredTimeMs = System.currentTimeMillis()
        launchingPackage = null
        launchingTimestamp = 0L
    }

    @Synchronized
    fun attachDbRowId(packageName: String, dbRowId: Long) {
        if (activeSessionPackage == packageName) {
            activeSessionDbId = dbRowId
        }
    }

    /**
     * Checks whether session should be finalized when user switches away.
     * Respects 15-second grace period against system dialogs.
     */
    @Synchronized
    fun shouldFinaliseOnNonTarget(now: Long = System.currentTimeMillis()): Boolean {
        if (activeSessionPackage == null) return false
        val timeSinceSeen = now - lastSeenMonitoredTimeMs
        return timeSinceSeen > SESSION_GRACE_PERIOD_MS
    }

    /**
     * Atomically clears the active session state and returns the DB row id to finalise
     * (or -1L if no persisted session was open).
     */
    @Synchronized
    fun consumeSessionForFinalisation(): Long {
        val dbId = activeSessionDbId
        activePackage = null
        activeSessionPackage = null
        activeSessionStartTime = 0L
        activeSessionIntent = "Quick check"
        activeSessionDbId = -1L
        launchingPackage = null
        launchingTimestamp = 0L
        lastSeenMonitoredTimeMs = 0L
        return dbId
    }

    @Synchronized
    fun clearSession() {
        consumeSessionForFinalisation()
    }

    fun isSessionActiveFor(packageName: String): Boolean =
        activeSessionPackage == packageName

    fun isSessionActiveOrLaunchingFor(packageName: String): Boolean {
        if (activeSessionPackage == packageName) return true
        val launching = launchingPackage
        val now = System.currentTimeMillis()
        if (launching == packageName) {
            val elapsed = now - launchingTimestamp
            if (elapsed < 10_000L) {
                return true
            }
        }
        if (activeSessionPackage == packageName && (now - lastSeenMonitoredTimeMs < SESSION_GRACE_PERIOD_MS)) {
            return true
        }
        return false
    }
}
