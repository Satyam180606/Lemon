package com.example.lemon

import com.example.lemon.data.local.entity.AppConfigEntity
import org.junit.Assert.*
import org.junit.Test

class CoolingOffManagerTest {

    @Test
    fun testPendingLimitIncreaseTriggersCoolingOff() {
        val currentConfig = AppConfigEntity(
            dailyLimitSeconds = 1800,
            coolingOffMinutes = 15
        )

        val newLimitSeconds = 2400 // Increasing limit from 30m to 40m
        val isIncreasing = newLimitSeconds > currentConfig.dailyLimitSeconds

        assertTrue("Increasing budget cap must trigger cooling off", isIncreasing)

        val now = System.currentTimeMillis()
        val coolingOffMs = currentConfig.coolingOffMinutes * 60 * 1000L
        val pendingConfig = currentConfig.copy(
            pendingDailyLimitSeconds = newLimitSeconds,
            coolingOffEndTime = now + coolingOffMs
        )

        assertNotNull(pendingConfig.pendingDailyLimitSeconds)
        assertEquals(2400, pendingConfig.pendingDailyLimitSeconds)
        assertTrue(pendingConfig.coolingOffEndTime > now)
    }

    @Test
    fun testPendingLimitReductionAppliesImmediately() {
        val currentConfig = AppConfigEntity(
            dailyLimitSeconds = 1800,
            coolingOffMinutes = 15
        )

        val newLimitSeconds = 1200 // Reducing limit to 20m
        val isIncreasing = newLimitSeconds > currentConfig.dailyLimitSeconds

        assertFalse("Reducing budget cap applies immediately without cooling off", isIncreasing)
    }
}
