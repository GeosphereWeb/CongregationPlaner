package de.geosphere.congregationplaner.presentation.text

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.date_day_month
import congregationplaner.shared.generated.resources.date_day_range
import congregationplaner.shared.generated.resources.months
import congregationplaner.shared.generated.resources.weekdays
import congregationplaner.shared.generated.resources.weekdays_short
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * Names and order of dates in one language. The patterns take day and month ([dayMonthPattern]) or first day, last
 * day and month ([dayRangePattern]). Outgoing texts such as WhatsApp messages stay German and do not use this.
 */
internal data class DateTexts(
    val weekdays: List<String>,
    val weekdaysShort: List<String>,
    val months: List<String>,
    val dayMonthPattern: String,
    val dayRangePattern: String,
) {
    fun weekday(date: LocalDate): String = weekdays[date.dayOfWeek.isoDayNumber - 1]

    private fun month(date: LocalDate): String = months[date.month.ordinal]

    /** "1. November" */
    fun dayMonth(date: LocalDate): String = dayMonthPattern.fill("${date.day}", month(date))

    /** "Sonntag, 1. November" */
    fun weekdayDayMonth(date: LocalDate): String = "${weekday(date)}, ${dayMonth(date)}"

    /** "So, 1. November" */
    fun shortWeekdayDayMonth(date: LocalDate): String =
        "${weekdaysShort[date.dayOfWeek.isoDayNumber - 1]}, ${dayMonth(date)}"

    /** "11.–13. Juni", across months "30. Mai – 2. Juni". */
    fun range(start: LocalDate, end: LocalDate): String = if (start.month == end.month && start.year == end.year) {
        dayRangePattern.fill("${start.day}", "${end.day}", month(end))
    } else {
        "${dayMonth(start)} – ${dayMonth(end)}"
    }

    /** "November 2026" as a heading. */
    fun monthYear(date: LocalDate): String = "${month(date).replaceFirstChar { it.uppercase() }} ${date.year}"

    /** "1. November 2026" */
    fun dayMonthYear(date: LocalDate): String = "${dayMonth(date)} ${date.year}"

    private fun String.fill(vararg values: String): String =
        values.foldIndexed(this) { index, text, value -> text.replace("%${index + 1}\$s", value) }
}

@Composable
internal fun rememberDateTexts() = DateTexts(
    weekdays = stringArrayResource(Res.array.weekdays),
    weekdaysShort = stringArrayResource(Res.array.weekdays_short),
    months = stringArrayResource(Res.array.months),
    dayMonthPattern = stringResource(Res.string.date_day_month),
    dayRangePattern = stringResource(Res.string.date_day_range),
)
