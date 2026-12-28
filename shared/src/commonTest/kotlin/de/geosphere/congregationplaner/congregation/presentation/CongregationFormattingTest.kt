package de.geosphere.congregationplaner.congregation.presentation

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class CongregationFormattingTest {
    @Test
    fun `weekday names cover monday to sunday and invalid values`() {
        val names = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
        assertEquals(names, (1..7).map { weekdayName(it, names, "?") })
        assertEquals("?", weekdayName(0, names, "?"))
        assertEquals("?", weekdayName(8, names, "?"))
    }

    @Test
    fun `meeting time is formatted with two digit hour and minute`() {
        assertEquals("09:05", LocalTime(9, 5).toInputValue())
        assertEquals("19:30", LocalTime(19, 30).toInputValue())
    }
}
