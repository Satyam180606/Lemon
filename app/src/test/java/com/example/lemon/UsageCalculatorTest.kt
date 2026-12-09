package com.example.lemon

import com.example.lemon.data.local.entity.AppUsageEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageCalculatorTest {

    @Test
    fun `per-app remaining seconds calculated correctly`() {
        val app = MonitoredAppEntity(
            packageName = "com.instagram.android",
            label = "Instagram",
            dailyLimitSeconds = 1800
        )
        val usage = AppUsageEntity(
            date = "2026-12-07",
            packageName = "com.instagram.android",
            usedSeconds = 1750
        )

        val remainingSeconds = (app.dailyLimitSeconds - usage.usedSeconds).coerceAtLeast(0)

        assertEquals(50, remainingSeconds)
        assertFalse(usage.usedSeconds >= app.dailyLimitSeconds)
    }

    @Test
    fun `per-app quota exhausted when used reaches limit`() {
        val app = MonitoredAppEntity(
            packageName = "com.instagram.android",
            label = "Instagram",
            dailyLimitSeconds = 1800
        )
        val usage = AppUsageEntity(
            date = "2026-12-07",
            packageName = "com.instagram.android",
            usedSeconds = 1800
        )
        assertTrue(usage.usedSeconds >= app.dailyLimitSeconds)
    }

    @Test
    fun `remaining seconds never goes negative`() {
        val app = MonitoredAppEntity(
            packageName = "com.instagram.android",
            label = "Instagram",
            dailyLimitSeconds = 1800
        )
        val usage = AppUsageEntity(
            date = "2026-12-07",
            packageName = "com.instagram.android",
            usedSeconds = 2100
        )
        val remaining = (app.dailyLimitSeconds - usage.usedSeconds).coerceAtLeast(0)
        assertEquals(0, remaining)
    }
}
