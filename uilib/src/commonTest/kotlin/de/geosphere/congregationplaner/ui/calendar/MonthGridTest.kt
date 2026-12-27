package de.geosphere.congregationplaner.ui.calendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DATE = "%1\$s. %2\$s %3\$s"

class MonthGridTest {
    // Lower case like Dutch, so that the title has to capitalise.
    private val months = List(10) { "" } + listOf("november", "december")

    @Test
    fun `november 2026 starts on sunday with six leading blanks`() {
        val grid = monthGrid(YearMonth(2026, 11))

        assertEquals(List(6) { null }, grid.take(6))
        assertEquals(LocalDate(2026, 11, 1), grid[6])
        assertEquals(42, grid.size)
    }

    @Test
    fun `month starting on monday has no leading blank`() {
        val grid = monthGrid(YearMonth(2026, 6))

        assertEquals(LocalDate(2026, 6, 1), grid[0])
        assertEquals(35, grid.size)
    }

    @Test
    fun `leap february has 29 days`() {
        val days = monthGrid(YearMonth(2028, 2)).filterNotNull()

        assertEquals(29, days.size)
        assertEquals(LocalDate(2028, 2, 29), days.last())
    }

    @Test
    fun `title names month and year`() {
        assertEquals("November 2026", YearMonth(2026, 11).title(months))
    }

    @Test
    fun `day description names the date and whether it is free`() {
        val free = LocalDate(2026, 12, 6).dayDescription(months, DATE, "%1\$s, frei")
        val taken = LocalDate(2026, 12, 7).dayDescription(months, DATE, null)

        assertEquals("6. december 2026, frei", free)
        assertEquals("7. december 2026", taken)
    }
}
