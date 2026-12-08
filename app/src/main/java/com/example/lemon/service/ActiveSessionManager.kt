package com.example.lemon.service

/**
 * In-memory singleton tracking the currently active or launching monitored app session.
 * All mutations are synchronized so concurrent events from AccessibilityService
 * and FocusMonitoringService never double-finalise or race on session state.
 */
object ActiveSessionManager {

    val TARGET_APPS = setOf(
        "com.instagram.android",
        "com.snapchat.android",
        "com.google.android.youtube"
    )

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

    @Synchronized
    fun markLaunching(packageName: String) {
        launchingPackage = packageName
        launchingTimestamp = System.currentTimeMillis()
    }

    @Synchronized
    fun onPackageForegrounded(packageName: String) {
        activePackage = packageName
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
        if (launching == packageName) {
            val elapsed = System.currentTimeMillis() - launchingTimestamp
            if (elapsed < 10_000L) {
                return true
            }
        }
        return false
    }
}
