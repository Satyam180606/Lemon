package com.example.lemon.service

/**
 * In-memory singleton tracking the currently active monitored app session.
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
        return dbId
    }

    @Synchronized
    fun clearSession() {
        consumeSessionForFinalisation()
    }

    fun isSessionActiveFor(packageName: String): Boolean =
        activeSessionPackage == packageName
}
