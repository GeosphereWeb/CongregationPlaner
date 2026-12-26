package de.geosphere.congregationplaner.presentation.text

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateTextsTest {
    @Test
    fun `german dates`() {
        assertEquals("Sonntag, 1. November", germanDates.weekdayDayMonth(LocalDate(2026, 11, 1)))
        assertEquals("Montag, 15. März", germanDates.weekdayDayMonth(LocalDate(2027, 3, 15)))
        assertEquals("November 2026", germanDates.monthYear(LocalDate(2026, 11, 1)))
        assertEquals("1. November 2026", germanDates.dayMonthYear(LocalDate(2026, 11, 1)))
    }

    @Test
    fun `another language changes order and punctuation`() {
        val dutch = germanDates.copy(
            months = List(12) { "juni" },
            dayMonthPattern = "%1\$s %2\$s",
            dayRangePattern = "%1\$s–%2\$s %3\$s",
        )

        assertEquals("11–13 juni", dutch.range(LocalDate(2027, 6, 11), LocalDate(2027, 6, 13)))
        assertEquals("11 juni 2027", dutch.dayMonthYear(LocalDate(2027, 6, 11)))
        assertEquals("Juni 2027", dutch.monthYear(LocalDate(2027, 6, 11)))
    }
}
