package com.example.lemon

import com.example.lemon.data.local.entity.DailyUsageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageCalculatorTest {

    @Test
    fun `shared pool remaining seconds calculated correctly`() {
        val dailyUsage = DailyUsageEntity(
            date = "2026-12-07",
            totalUsedSeconds = 1750,
            instagramSeconds = 600,
            snapchatSeconds = 600,
            youtubeSeconds = 550
        )

        val dailyLimitSeconds = 1800
        val remainingSeconds = (dailyLimitSeconds - dailyUsage.totalUsedSeconds).coerceAtLeast(0)

        assertEquals(50, remainingSeconds)
        assertFalse(dailyUsage.totalUsedSeconds >= dailyLimitSeconds)
    }

    @Test
    fun `quota exhausted when total reaches limit`() {
        val usage = DailyUsageEntity(date = "2026-12-07", totalUsedSeconds = 1800)
        assertTrue(usage.totalUsedSeconds >= 1800)
    }

    @Test
    fun `remaining seconds never goes negative`() {
        val usage = DailyUsageEntity(date = "2026-12-07", totalUsedSeconds = 2100)
        val remaining = (1800 - usage.totalUsedSeconds).coerceAtLeast(0)
        assertEquals(0, remaining)
    }

    @Test
    fun `per-app seconds sum equals total`() {
        val insta = 600
        val snap = 700
        val yt = 500
        val usage = DailyUsageEntity(
            date = "2026-12-07",
            totalUsedSeconds = insta + snap + yt,
            instagramSeconds = insta,
            snapchatSeconds = snap,
            youtubeSeconds = yt
        )
        assertEquals(usage.totalUsedSeconds, usage.instagramSeconds + usage.snapchatSeconds + usage.youtubeSeconds)
    }
}
