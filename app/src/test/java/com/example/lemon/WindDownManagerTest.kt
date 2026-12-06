package com.example.lemon

import com.example.lemon.data.repository.FocusRepository
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class WindDownManagerTest {

    @Test
    fun testWindDownActiveLateNight() {
        // 23:00 (within 22:30 to 07:00)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
        }
        val isWindDown = FocusRepository.isWindDownActive(cal, "22:30", "07:00")
        assertTrue("23:00 should be inside Wind-Down range", isWindDown)
    }

    @Test
    fun testWindDownActiveEarlyMorning() {
        // 03:15 (within 22:30 to 07:00)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 3)
            set(Calendar.MINUTE, 15)
        }
        val isWindDown = FocusRepository.isWindDownActive(cal, "22:30", "07:00")
        assertTrue("03:15 should be inside Wind-Down range", isWindDown)
    }

    @Test
    fun testWindDownInactiveDaytime() {
        // 14:30 (outside 22:30 to 07:00)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 30)
        }
        val isWindDown = FocusRepository.isWindDownActive(cal, "22:30", "07:00")
        assertFalse("14:30 should NOT be inside Wind-Down range", isWindDown)
    }

    @Test
    fun testWindDownExactBoundaries() {
        // 07:00 boundary
        val calEnd = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 0)
        }
        assertFalse("07:00 should be outside Wind-Down range", FocusRepository.isWindDownActive(calEnd, "22:30", "07:00"))

        // 22:30 boundary
        val calStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 22)
            set(Calendar.MINUTE, 30)
        }
        assertTrue("22:30 should be inside Wind-Down range", FocusRepository.isWindDownActive(calStart, "22:30", "07:00"))
    }
}
