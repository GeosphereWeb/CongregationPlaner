package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_view_calendar
import congregationplaner.shared.generated.resources.request_view_list
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import org.jetbrains.compose.resources.StringResource

/** How the free days are shown in the assign dialog. */
internal enum class AssignView(val label: StringResource) {
    LIST(Res.string.request_view_list),
    CALENDAR(Res.string.request_view_calendar),
}

/** The months the assign calendar can show: from [first] to [last], opening on [start]. */
internal data class CalendarMonths(val first: YearMonth, val start: YearMonth, val last: YearMonth) {
    /** The month before [shown], or `null` at [first]. */
    fun previous(shown: YearMonth): YearMonth? = shown.minusMonth().takeIf { it >= first }

    /** The month after [shown], or `null` at [last]. */
    fun next(shown: YearMonth): YearMonth? = shown.plusMonth().takeIf { it <= last }
}

/** Opens on the month of the first free [slots] and pages from the month of [today] to the last free one. */
internal fun calendarMonths(slots: List<TalkSlot>, today: LocalDate): CalendarMonths? {
    if (slots.isEmpty()) return null
    return CalendarMonths(
        today.yearMonthOf(),
        slots.minOf { it.date }.yearMonthOf(),
        slots.maxOf { it.date }.yearMonthOf(),
    )
}

private fun LocalDate.yearMonthOf() = YearMonth(year, month)

/** The days that can be picked in the calendar. */
internal fun List<TalkSlot>.freeDays(): Set<LocalDate> = mapTo(mutableSetOf()) { it.date }

/** The slot on the picked [date], or `null` if that day is not free. */
internal fun List<TalkSlot>.slotOn(date: LocalDate): TalkSlot? = firstOrNull { it.date == date }
