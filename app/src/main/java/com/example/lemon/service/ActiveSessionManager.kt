package com.example.lemon.service

/**
 * In-memory state shared between the accessibility service and the UI.
 *
 * - [monitoredPackages]: which apps Lemon watches (kept in sync with the database).
 * - [foregroundPackage]: the app currently in front.
 * - session: opened by the Pause Gate when the user taps "Continue". While a session
 *   exists for the foreground app, its seconds are counted against ITS OWN limit.
 * - [gateVisible]: true only while the Pause Gate is on screen (between onStart/onStop).
 */
object ActiveSessionManager {

    @Volatile var monitoredPackages: Set<String> = setOf(
        "com.instagram.android",
        "com.snapchat.android",
        "com.google.android.youtube"
    )

    @Volatile var foregroundPackage: String? = null
    @Volatile var gateVisible: Boolean = false

    @Volatile var sessionPackage: String? = null
        private set

    @Volatile var sessionDbId: Long = -1L
        private set

    fun isMonitored(packageName: String): Boolean = packageName in monitoredPackages

    @Synchronized
    fun beginSession(packageName: String) {
        sessionPackage = packageName
        sessionDbId = -1L
    }

    /** Returns false if the session already ended (caller should finalise the row itself). */
    @Synchronized
    fun attachDbId(packageName: String, dbId: Long): Boolean {
        if (sessionPackage != packageName) return false
        sessionDbId = dbId
        return true
    }

    /** Ends the session; returns the DB row id to finalise, or -1 if there is none. */
    @Synchronized
    fun endSession(): Long {
        val id = sessionDbId
        sessionPackage = null
        sessionDbId = -1L
        return id
    }

    fun hasSessionFor(packageName: String): Boolean = sessionPackage == packageName
}
