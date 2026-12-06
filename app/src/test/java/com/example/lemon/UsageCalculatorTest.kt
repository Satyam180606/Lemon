package com.example.lemon

import com.example.lemon.data.local.entity.DailyUsageEntity
import org.junit.Assert.*
import org.junit.Test

class UsageCalculatorTest {

    @Test
    fun testSharedPoolUsageCalculation() {
        val dailyUsage = DailyUsageEntity(
            date = "2026-12-06",
            totalUsedSeconds = 1750,
            instagramSeconds = 600,
            snapchatSeconds = 600,
            youtubeSeconds = 550
        )

        val dailyLimitSeconds = 1800 // 30 minutes
        val remainingSeconds = (dailyLimitSeconds - dailyUsage.totalUsedSeconds).coerceAtLeast(0)

        assertEquals(50, remainingSeconds)
        assertFalse(dailyUsage.totalUsedSeconds >= dailyLimitSeconds)

        val updatedUsage = dailyUsage.copy(totalUsedSeconds = 1800)
        assertTrue("Quota is exhausted when totalUsedSeconds reaches 1800", updatedUsage.totalUsedSeconds >= dailyLimitSeconds)
    }
}
