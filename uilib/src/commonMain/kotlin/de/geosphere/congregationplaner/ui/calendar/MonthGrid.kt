package de.geosphere.congregationplaner.ui.calendar

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus

private const val DAYS_PER_WEEK = 7

private val GERMAN_MONTH_NAMES = listOf(
    "Januar", "Februar", "März", "April", "Mai", "Juni",
    "Juli", "August", "September", "Oktober", "November", "Dezember",
)

/** Weekday headers of the grid, the week starts on Monday. */
val WEEKDAY_HEADERS = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

/** The days of [month] in full weeks from Monday; cells outside the month are `null`. */
fun monthGrid(month: YearMonth): List<LocalDate?> {
    val first = month.firstDay
    val leading = first.dayOfWeek.isoDayNumber - 1
    val days = List(month.numberOfDays) { first.plus(DatePeriod(days = it)) }
    val trailing = (DAYS_PER_WEEK - (leading + days.size) % DAYS_PER_WEEK) % DAYS_PER_WEEK
    return List(leading) { null } + days + List(trailing) { null }
}

/** German title of the month, e.g. `November 2026`. */
fun YearMonth.germanTitle(): String = "${GERMAN_MONTH_NAMES[month.number - 1]} $year"

/** Screen reader text of a day, e.g. `6. Dezember 2026, frei`. */
fun LocalDate.dayDescription(isFree: Boolean): String =
    "$day. ${GERMAN_MONTH_NAMES[month.number - 1]} $year" + if (isFree) ", frei" else ""
