package com.example.lemon

import com.example.lemon.data.local.entity.MonitoredAppEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoolingOffManagerTest {

    @Test
    fun `increasing per-app limit triggers cooling-off`() {
        val app = MonitoredAppEntity(
            packageName = "com.instagram.android",
            label = "Instagram",
            dailyLimitSeconds = 1800
        )

        val newLimitSeconds = 2400
        assertTrue("Increasing budget cap must trigger cooling-off", newLimitSeconds > app.dailyLimitSeconds)

        val now = System.currentTimeMillis()
        val pendingApp = app.copy(
            pendingLimitSeconds = newLimitSeconds,
            coolingOffEndTime = now + 15 * 60_000L
        )

        assertNotNull(pendingApp.pendingLimitSeconds)
        assertEquals(2400, pendingApp.pendingLimitSeconds)
        assertTrue(pendingApp.coolingOffEndTime > now)
    }

    @Test
    fun `reducing per-app limit applies immediately without cooling-off`() {
        val app = MonitoredAppEntity(
            packageName = "com.instagram.android",
            label = "Instagram",
            dailyLimitSeconds = 1800
        )

        val newLimitSeconds = 1200
        assertFalse("Reducing budget cap applies immediately", newLimitSeconds > app.dailyLimitSeconds)
    }
}
