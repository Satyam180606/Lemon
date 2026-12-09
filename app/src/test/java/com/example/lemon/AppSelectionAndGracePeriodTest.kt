package com.example.lemon

import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.service.ActiveSessionManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSelectionAndGracePeriodTest {

    @After
    fun tearDown() {
        ActiveSessionManager.endSession()
    }

    @Test
    fun `isMonitored respects ActiveSessionManager monitored packages`() {
        ActiveSessionManager.monitoredPackages = setOf("com.snapchat.android", "com.google.android.youtube")

        assertFalse(
            "Instagram should not be monitored when removed from monitoredPackages",
            ActiveSessionManager.isMonitored("com.instagram.android")
        )
        assertTrue(
            "Snapchat should be monitored when in monitoredPackages",
            ActiveSessionManager.isMonitored("com.snapchat.android")
        )
        assertTrue(
            "YouTube should be monitored when in monitoredPackages",
            ActiveSessionManager.isMonitored("com.google.android.youtube")
        )
    }

    @Test
    fun `default apps set contains Instagram Snapchat and YouTube`() {
        assertTrue(FocusRepository.DEFAULT_PACKAGES.contains("com.instagram.android"))
        assertTrue(FocusRepository.DEFAULT_PACKAGES.contains("com.snapchat.android"))
        assertTrue(FocusRepository.DEFAULT_PACKAGES.contains("com.google.android.youtube"))
    }
}
