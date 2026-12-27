package de.geosphere.congregationplaner.ui.calendar

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus

private const val DAYS_PER_WEEK = 7

/** The days of [month] in full weeks from Monday; cells outside the month are `null`. */
fun monthGrid(month: YearMonth): List<LocalDate?> {
    val first = month.firstDay
    val leading = first.dayOfWeek.isoDayNumber - 1
    val days = List(month.numberOfDays) { first.plus(DatePeriod(days = it)) }
    val trailing = (DAYS_PER_WEEK - (leading + days.size) % DAYS_PER_WEEK) % DAYS_PER_WEEK
    return List(leading) { null } + days + List(trailing) { null }
}

/** Title of the month, e.g. `November 2026`. */
internal fun YearMonth.title(monthNames: List<String>): String =
    "${monthNames[month.number - 1].replaceFirstChar { it.uppercase() }} $year"

/**
 * Screen reader text of a day, e.g. `6. Dezember 2026, frei`. [datePattern] takes day, month and year, [freePattern]
 * takes that date and is `null` for a day that is not free.
 */
internal fun LocalDate.dayDescription(monthNames: List<String>, datePattern: String, freePattern: String?): String {
    val date = datePattern.replace("%1\$s", "$day")
        .replace("%2\$s", monthNames[month.number - 1])
        .replace("%3\$s", "$year")
    return freePattern?.replace("%1\$s", date) ?: date
}
