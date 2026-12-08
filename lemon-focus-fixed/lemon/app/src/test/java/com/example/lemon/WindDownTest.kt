package com.example.lemon

import com.example.lemon.data.repository.FocusRepository
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class WindDownTest {

    private fun calAt(hour: Int, minute: Int) = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }

    @Test fun `23h00 is inside wind-down`() =
        assertTrue(FocusRepository.isWindDownActive(calAt(23, 0)))

    @Test fun `03h15 is inside wind-down`() =
        assertTrue(FocusRepository.isWindDownActive(calAt(3, 15)))

    @Test fun `14h30 is outside wind-down`() =
        assertFalse(FocusRepository.isWindDownActive(calAt(14, 30)))

    @Test fun `22h30 boundary is inside wind-down`() =
        assertTrue(FocusRepository.isWindDownActive(calAt(22, 30)))

    @Test fun `07h00 boundary is outside wind-down`() =
        assertFalse(FocusRepository.isWindDownActive(calAt(7, 0)))

    @Test fun `12h00 noon is outside wind-down`() =
        assertFalse(FocusRepository.isWindDownActive(calAt(12, 0)))
}
