package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_view_calendar
import congregationplaner.shared.generated.resources.request_view_list
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AssignDayCalendarTest {
    private val today = LocalDate(2026, 11, 29)

    private fun slot(date: LocalDate) = TalkSlot(date, LocalTime(10, 0))

    @Test
    fun `no slots gives no calendar`() {
        assertNull(calendarMonths(emptyList(), today))
    }

    @Test
    fun `calendar starts at first free month and pages back to today`() {
        val slots = listOf(slot(LocalDate(2027, 1, 10)), slot(LocalDate(2027, 3, 7)))

        assertEquals(
            CalendarMonths(YearMonth(2026, 11), YearMonth(2027, 1), YearMonth(2027, 3)),
            calendarMonths(slots, today),
        )
    }

    @Test
    fun `slot today keeps everything in this month`() {
        val month = YearMonth(2026, 11)

        assertEquals(CalendarMonths(month, month, month), calendarMonths(listOf(slot(today)), today))
    }

    @Test
    fun `paging stops at the first and last month`() {
        val months = CalendarMonths(YearMonth(2026, 11), YearMonth(2027, 1), YearMonth(2027, 3))

        assertEquals(YearMonth(2026, 12), months.previous(YearMonth(2027, 1)))
        assertNull(months.previous(YearMonth(2026, 11)))
        assertEquals(YearMonth(2027, 3), months.next(YearMonth(2027, 2)))
        assertNull(months.next(YearMonth(2027, 3)))
    }

    @Test
    fun `picked day finds its slot`() {
        val first = slot(LocalDate(2026, 12, 6))
        val slots = listOf(first, slot(LocalDate(2026, 12, 13)))

        assertEquals(first, slots.slotOn(LocalDate(2026, 12, 6)))
        assertNull(slots.slotOn(LocalDate(2026, 12, 7)))
        assertEquals(setOf(LocalDate(2026, 12, 6), LocalDate(2026, 12, 13)), slots.freeDays())
    }

    @Test
    fun `view switch offers list first and then calendar`() {
        assertEquals(
            listOf(Res.string.request_view_list, Res.string.request_view_calendar),
            AssignView.entries.map {
                it.label
            },
        )
    }
}
