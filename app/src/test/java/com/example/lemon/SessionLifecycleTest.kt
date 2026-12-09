package com.example.lemon

import com.example.lemon.data.local.entity.SessionLogEntity
import com.example.lemon.service.ActiveSessionManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionLifecycleTest {

    @After
    fun tearDown() {
        ActiveSessionManager.endSession()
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
        ActiveSessionManager.beginSession(pkg)

        assertTrue(ActiveSessionManager.hasSessionFor(pkg))
        assertEquals(-1L, ActiveSessionManager.sessionDbId)

        val attached = ActiveSessionManager.attachDbId(pkg, 42L)
        assertTrue(attached)
        assertEquals(42L, ActiveSessionManager.sessionDbId)

        val consumedFirst = ActiveSessionManager.endSession()
        assertEquals(42L, consumedFirst)
        assertFalse(ActiveSessionManager.hasSessionFor(pkg))

        val consumedSecond = ActiveSessionManager.endSession()
        assertEquals(-1L, consumedSecond)
    }
}
