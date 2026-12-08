package com.example.lemon

import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.service.ActiveSessionManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSelectionAndGracePeriodTest {

    @After
    fun tearDown() {
        ActiveSessionManager.clearSession()
    }

    @Test
    fun `isPackageMonitored respects AppConfig toggles`() {
        val configWithInstagramDisabled = AppConfigEntity(
            monitorInstagram = false,
            monitorSnapchat = true,
            monitorYoutube = true
        )

        assertFalse(
            "Instagram should not be monitored when monitorInstagram is false",
            FocusRepository.isPackageMonitored("com.instagram.android", configWithInstagramDisabled)
        )
        assertTrue(
            "Snapchat should be monitored when monitorSnapchat is true",
            FocusRepository.isPackageMonitored("com.snapchat.android", configWithInstagramDisabled)
        )
        assertTrue(
            "YouTube should be monitored when monitorYoutube is true",
            FocusRepository.isPackageMonitored("com.google.android.youtube", configWithInstagramDisabled)
        )
    }

    @Test
    fun `session grace period prevents premature session termination on system popups`() {
        val pkg = "com.snapchat.android"
        ActiveSessionManager.startSession(pkg, "Quick check")

        val now = System.currentTimeMillis()

        // Within 15-second grace period (e.g., 5 seconds elapsed during a camera permission or share popup)
        assertFalse(
            "Session should NOT finalize within 15s grace period",
            ActiveSessionManager.shouldFinaliseOnNonTarget(now + 5000L)
        )

        // After 15-second grace period (e.g., 20 seconds elapsed on launcher or another app)
        assertTrue(
            "Session SHOULD finalize after 15s grace period expires",
            ActiveSessionManager.shouldFinaliseOnNonTarget(now + 20000L)
        )
    }
}
