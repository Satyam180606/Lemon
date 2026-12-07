package com.example.lemon

import com.example.lemon.data.repository.FocusRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WindDownManagerTest {

    private fun calAt(hour: Int, minute: Int): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }

    @Test
    fun `23h00 is inside wind-down`() {
        assertTrue(FocusRepository.isWindDownActive(calAt(23, 0), "22:30", "07:00"))
    }

    @Test
    fun `03h15 is inside wind-down`() {
        assertTrue(FocusRepository.isWindDownActive(calAt(3, 15), "22:30", "07:00"))
    }

    @Test
    fun `14h30 is outside wind-down`() {
        assertFalse(FocusRepository.isWindDownActive(calAt(14, 30), "22:30", "07:00"))
    }

    @Test
    fun `12h00 noon is outside wind-down`() {
        assertFalse(FocusRepository.isWindDownActive(calAt(12, 0), "22:30", "07:00"))
    }

    @Test
    fun `exact boundary 22h30 inside and 07h00 outside`() {
        assertTrue(FocusRepository.isWindDownActive(calAt(22, 30), "22:30", "07:00"))
        assertFalse(FocusRepository.isWindDownActive(calAt(7, 0), "22:30", "07:00"))
    }
}
