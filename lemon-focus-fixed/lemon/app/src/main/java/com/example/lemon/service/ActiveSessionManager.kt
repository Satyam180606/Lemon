package com.example.lemon.service

/**
 * In-memory singleton tracking the currently active monitored app session.
 *
 * Key invariant: once [markLaunching] is called for a package, the accessibility
 * service will NOT fire the Pause Gate for that package until [clearSession] is
 * called — even if the DB row hasn't been written yet. This prevents the race where
 * PauseGateActivity launches the target app, the app fires accessibility events
 * before the coroutine writing the session row completes, and the service sends the
 * user back to home mid-session.
 */
object ActiveSessionManager {

    @Volatile var activePackage: String? = null
        private set

    @Volatile var activeSessionPackage: String? = null
        private set

    @Volatile var activeSessionStartTime: Long = 0L
        private set

    @Volatile var activeSessionIntent: String = "Quick check"
        private set

    /** Persisted DB row id so we can stamp the real end-time on close. */
    @Volatile var activeSessionDbId: Long = -1L
        private set

    /**
     * Set by PauseGateActivity the moment the user taps "Continue", BEFORE the
     * target app is launched. Cleared only by clearSession().
     * This covers the gap between app launch and DB row creation.
     */
    @Volatile var launchingPackage: String? = null
        private set

    fun onPackageForegrounded(packageName: String) {
        activePackage = packageName
    }

    /**
     * Called synchronously from PauseGateActivity.onProceed() before startActivity().
     * Marks the package as "in flight" so the service won't bounce it.
     */
    fun markLaunching(packageName: String, intentCategory: String) {
        launchingPackage = packageName
        activeSessionIntent = intentCategory
    }

    /**
     * Called once the DB row is created, to attach the row id.
     * Also promotes launchingPackage → activeSessionPackage.
     */
    fun startSession(packageName: String, intentCategory: String, dbRowId: Long) {
        activeSessionPackage = packageName
        activeSessionStartTime = System.currentTimeMillis()
        activeSessionIntent = intentCategory
        activeSessionDbId = dbRowId
        // launchingPackage stays set until clearSession() — belt-and-suspenders
    }

    fun clearSession() {
        activeSessionPackage = null
        launchingPackage = null
        activeSessionStartTime = 0L
        activeSessionIntent = "Quick check"
        activeSessionDbId = -1L
        activePackage = null
    }

    /**
     * Returns true if the service should allow the app through without a Pause Gate.
     * True when EITHER the session row is fully open OR we're in the launch window
     * between "user tapped continue" and "DB write finished".
     */
    fun isSessionActiveOrLaunchingFor(packageName: String): Boolean =
        activeSessionPackage == packageName || launchingPackage == packageName
}
