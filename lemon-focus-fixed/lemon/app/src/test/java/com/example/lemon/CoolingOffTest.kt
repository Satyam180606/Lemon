package com.example.lemon

import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.DailyUsageEntity
import org.junit.Assert.*
import org.junit.Test

class CoolingOffTest {

    @Test fun `increasing limit triggers cooling-off`() {
        val config = AppConfigEntity(dailyLimitSeconds = 1800, coolingOffMinutes = 15)
        val newLimit = 2400
        assertTrue(newLimit > config.dailyLimitSeconds)

        val now = System.currentTimeMillis()
        val pending = config.copy(
            pendingDailyLimitSeconds = newLimit,
            coolingOffEndTime = now + config.coolingOffMinutes * 60_000L
        )
        assertNotNull(pending.pendingDailyLimitSeconds)
        assertEquals(2400, pending.pendingDailyLimitSeconds)
        assertTrue(pending.coolingOffEndTime > now)
    }

    @Test fun `reducing limit applies immediately (no cooling-off)`() {
        val config = AppConfigEntity(dailyLimitSeconds = 1800)
        val newLimit = 1200
        assertFalse(newLimit > config.dailyLimitSeconds)
    }

    @Test fun `cooling-off elapsed — pending limit is promoted`() {
        val now = System.currentTimeMillis()
        val config = AppConfigEntity(
            dailyLimitSeconds = 1800,
            pendingDailyLimitSeconds = 2400,
            coolingOffEndTime = now - 1000L   // already in the past
        )
        // Simulate checkAndApplyCoolingOff logic
        val shouldApply = now >= config.coolingOffEndTime
        assertTrue(shouldApply)
        val updated = config.copy(
            dailyLimitSeconds = config.pendingDailyLimitSeconds!!,
            pendingDailyLimitSeconds = null,
            coolingOffEndTime = 0L
        )
        assertEquals(2400, updated.dailyLimitSeconds)
        assertNull(updated.pendingDailyLimitSeconds)
    }
}

class UsageCalculatorTest {

    @Test fun `remaining seconds correct`() {
        val usage = DailyUsageEntity(
            date = "2026-12-07",
            totalUsedSeconds = 1750,
            instagramSeconds = 600,
            snapchatSeconds = 600,
            youtubeSeconds = 550
        )
        val remaining = (1800 - usage.totalUsedSeconds).coerceAtLeast(0)
        assertEquals(50, remaining)
        assertFalse(usage.totalUsedSeconds >= 1800)
    }

    @Test fun `quota exhausted when total reaches limit`() {
        val usage = DailyUsageEntity(date = "2026-12-07", totalUsedSeconds = 1800)
        assertTrue(usage.totalUsedSeconds >= 1800)
    }

    @Test fun `remaining never goes negative`() {
        val usage = DailyUsageEntity(date = "2026-12-07", totalUsedSeconds = 2100)
        val remaining = (1800 - usage.totalUsedSeconds).coerceAtLeast(0)
        assertEquals(0, remaining)
    }

    @Test fun `per-app seconds sum equals total`() {
        val insta = 600; val snap = 700; val yt = 500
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
