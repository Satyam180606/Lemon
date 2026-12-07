package com.example.lemon

import com.example.lemon.data.local.entity.SessionLogEntity
import com.example.lemon.service.ActiveSessionManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionLifecycleTest {

    @After
    fun tearDown() {
        ActiveSessionManager.clearSession()
    }

    @Test
    fun `session durationSeconds defaults to non-negative elapsed seconds`() {
        val start = 1_000_000L
        val end = 1_045_000L
        val entity = SessionLogEntity(
            packageName = "com.instagram.android",
            startTime = start,
            endTime = end,
            declaredIntent = "Quick check"
        )
        assertEquals(45, entity.durationSeconds)

        val negativeSpan = SessionLogEntity(
            packageName = "com.instagram.android",
            startTime = end,
            endTime = start,
            declaredIntent = "Quick check"
        )
        assertEquals(0, negativeSpan.durationSeconds)
    }

    @Test
    fun `active session lifecycle starts, attaches db id, and atomically finalises once`() {
        val pkg = "com.google.android.youtube"
        ActiveSessionManager.startSession(pkg, "Search specific tutorial/info")

        assertTrue(ActiveSessionManager.isSessionActiveFor(pkg))
        assertEquals(pkg, ActiveSessionManager.activePackage)
        assertEquals(-1L, ActiveSessionManager.activeSessionDbId)

        ActiveSessionManager.attachDbRowId(pkg, 42L)
        assertEquals(42L, ActiveSessionManager.activeSessionDbId)

        val consumedFirst = ActiveSessionManager.consumeSessionForFinalisation()
        assertEquals(42L, consumedFirst)
        assertFalse(ActiveSessionManager.isSessionActiveFor(pkg))
        assertNull(ActiveSessionManager.activePackage)

        // Second call must return -1L so finalisation never runs twice
        val consumedSecond = ActiveSessionManager.consumeSessionForFinalisation()
        assertEquals(-1L, consumedSecond)
    }
}
