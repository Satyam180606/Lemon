package com.example.lemon.service

object ActiveSessionManager {
    @Volatile
    var activePackage: String? = null
        private set

    @Volatile
    var activeSessionPackage: String? = null
        private set

    @Volatile
    var activeSessionStartTime: Long = 0L
        private set

    @Volatile
    var activeSessionIntent: String = "Quick check"
        private set

    fun onPackageForegrounded(packageName: String) {
        if (activePackage != packageName) {
            activePackage = packageName
            if (activeSessionPackage != packageName) {
                // Clear old active session if user switched away
                activeSessionPackage = null
            }
        }
    }

    fun startSession(packageName: String, intentCategory: String) {
        activeSessionPackage = packageName
        activeSessionStartTime = System.currentTimeMillis()
        activeSessionIntent = intentCategory
    }

    fun clearSession() {
        activeSessionPackage = null
        activeSessionStartTime = 0L
        activeSessionIntent = "Quick check"
    }

    fun isSessionActiveFor(packageName: String): Boolean {
        return activeSessionPackage == packageName
    }
}
