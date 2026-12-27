package de.geosphere.congregationplaner.talk.presentation.common

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val WEEKDAY_SHORT_NAMES = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

/** Display with weekday, e.g. `So, 25.10.2026`; German unless other short [weekdays] are passed. */
internal fun LocalDate.toDisplayText(weekdays: List<String> = WEEKDAY_SHORT_NAMES): String {
    val dayText = day.toString().padStart(2, '0')
    val monthText = month.number.toString().padStart(2, '0')
    return "${weekdays[dayOfWeek.isoDayNumber - 1]}, $dayText.$monthText.$year"
}

/** The date picker calculates in UTC midnight so that the time zone does not shift the date. */
internal fun LocalDate.toPickerMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

internal fun dateFromPickerMillis(millis: Long): LocalDate =
    Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

/** Short weekday, e.g. `So`. */
internal fun LocalDate.weekdayShortName(weekdays: List<String> = WEEKDAY_SHORT_NAMES): String =
    weekdays[dayOfWeek.isoDayNumber - 1]
