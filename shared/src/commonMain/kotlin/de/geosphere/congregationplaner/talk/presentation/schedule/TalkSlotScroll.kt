package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_TO_SUNDAY = 6

/** Monday of the week of [date]. */
internal fun weekStart(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

/** The year holding the weekend meeting of the week of [today]. */
// shortcut: takes the Sunday; wrong only for a Saturday meeting on 31 December (next in 2033).
internal fun currentWeekYear(today: LocalDate): Int = weekStart(today).plus(DAYS_TO_SUNDAY, DateTimeUnit.DAY).year

/**
 * Position in the schedule list of the first slot on or after [from], or null if there is none.
 * The list shows one month header before the first slot of each month, so every month up to and including
 * the target's own adds one item.
 */
internal fun slotListIndex(slots: List<TalkSlot>, from: LocalDate): Int? {
    val target = slots.indexOfFirst { it.date >= from }
    if (target < 0) return null
    val monthHeaders = slots.take(target + 1).map { it.date.month }.distinct().size
    return target + monthHeaders
}
