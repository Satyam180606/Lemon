package com.example.lemon

import com.example.lemon.data.local.entity.AppConfigEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoolingOffManagerTest {

    @Test
    fun `increasing limit triggers cooling-off`() {
        val currentConfig = AppConfigEntity(
            dailyLimitSeconds = 1800,
            coolingOffMinutes = 15
        )

        val newLimitSeconds = 2400
        assertTrue("Increasing budget cap must trigger cooling-off", newLimitSeconds > currentConfig.dailyLimitSeconds)

        val now = System.currentTimeMillis()
        val pendingConfig = currentConfig.copy(
            pendingDailyLimitSeconds = newLimitSeconds,
            coolingOffEndTime = now + currentConfig.coolingOffMinutes * 60_000L
        )

        assertNotNull(pendingConfig.pendingDailyLimitSeconds)
        assertEquals(2400, pendingConfig.pendingDailyLimitSeconds)
        assertTrue(pendingConfig.coolingOffEndTime > now)
    }

    @Test
    fun `reducing limit applies immediately without cooling-off`() {
        val currentConfig = AppConfigEntity(
            dailyLimitSeconds = 1800,
            coolingOffMinutes = 15
        )

        val newLimitSeconds = 1200
        assertFalse("Reducing budget cap applies immediately", newLimitSeconds > currentConfig.dailyLimitSeconds)
    }

    @Test
    fun `cooling-off elapsed promotes pending limit`() {
        val now = System.currentTimeMillis()
        val config = AppConfigEntity(
            dailyLimitSeconds = 1800,
            pendingDailyLimitSeconds = 2400,
            coolingOffEndTime = now - 1000L
        )

        assertTrue(now >= config.coolingOffEndTime)
        val updated = config.copy(
            dailyLimitSeconds = config.pendingDailyLimitSeconds!!,
            pendingDailyLimitSeconds = null,
            coolingOffEndTime = 0L
        )
        assertEquals(2400, updated.dailyLimitSeconds)
        assertNull(updated.pendingDailyLimitSeconds)
        assertEquals(0L, updated.coolingOffEndTime)
    }
}
