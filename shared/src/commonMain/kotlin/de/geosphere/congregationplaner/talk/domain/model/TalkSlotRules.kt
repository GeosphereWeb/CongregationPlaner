package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

private const val DAYS_PER_WEEK = 7

/** The slots from [today] on at which a talk is given (cancelled ones do not count), sorted by date. */
fun List<TalkSlot>.upcomingTalkSlots(today: LocalDate): List<TalkSlot> =
    distinctBy { it.date }.filter { it.date >= today && !it.talkCancelled }.sortedBy { it.date }

/** All days of the year [year] on the weekday [weekday] (1 = Monday … 7 = Sunday), ascending. */
fun datesOfWeekdayIn(year: Int, weekday: Int): List<LocalDate> {
    require(weekday in 1..DAYS_PER_WEEK) { "Der Wochentag muss zwischen 1 und 7 liegen." }
    var first = LocalDate(year, 1, 1)
    while (first.dayOfWeek.isoDayNumber != weekday) first = first.plus(1, DateTimeUnit.DAY)
    return generateSequence(first) { it.plus(DAYS_PER_WEEK, DateTimeUnit.DAY) }.takeWhile { it.year == year }.toList()
}
