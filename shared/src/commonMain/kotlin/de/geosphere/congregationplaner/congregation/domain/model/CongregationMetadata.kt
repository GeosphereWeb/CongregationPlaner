package de.geosphere.congregationplaner.congregation.domain.model

import kotlinx.datetime.LocalTime

private const val DEFAULT_MIDWEEK_WEEKDAY = 3
private const val DEFAULT_WEEKEND_WEEKDAY = 7
private val DEFAULT_MIDWEEK_TIME = LocalTime(19, 0)
private val DEFAULT_WEEKEND_TIME = LocalTime(17, 30)
private const val ENCODED_PART_COUNT = 5
private val WEEKDAYS = 1..DEFAULT_WEEKEND_WEEKDAY

/** Weekdays (1 = Monday … 7 = Sunday) and times of the two weekly meetings. */
data class MeetingTimes(
    val midweekWeekday: Int = DEFAULT_MIDWEEK_WEEKDAY,
    val midweekTime: LocalTime = DEFAULT_MIDWEEK_TIME,
    val weekendWeekday: Int = DEFAULT_WEEKEND_WEEKDAY,
    val weekendTime: LocalTime = DEFAULT_WEEKEND_TIME,
)

data class CongregationMetadata(
    val id: String = "",
    val name: String = "",
    val midweekMeetingTime: LocalTime = DEFAULT_MIDWEEK_TIME,
    val midweekMeetingWeekday: Int = DEFAULT_MIDWEEK_WEEKDAY,
    val weekendMeetingTime: LocalTime = DEFAULT_WEEKEND_TIME,
    val weekendMeetingWeekday: Int = DEFAULT_WEEKEND_WEEKDAY,
    /** Different times per calendar year; years without an entry use the default times above. */
    val yearlyMeetingTimes: Map<Int, MeetingTimes> = emptyMap(),
    /** How far the home page shows the slots with a week event (ADR-0037). */
    val eventHorizon: EventHorizon = EventHorizon(),
    /** Address of the Kingdom Hall, as location in the calendar entry for speakers; empty if not maintained. */
    val hallAddress: String = "",
) {
    val defaultMeetingTimes: MeetingTimes
        get() = MeetingTimes(midweekMeetingWeekday, midweekMeetingTime, weekendMeetingWeekday, weekendMeetingTime)

    fun meetingTimesFor(year: Int): MeetingTimes = yearlyMeetingTimes[year] ?: defaultMeetingTimes

    /** Not saved yet; only creating assigns the ID. */
    val isNew: Boolean get() = id.isBlank()

    companion object {
        const val MAX_HALL_ADDRESS_LENGTH = 200
    }
}

/**
 * Storage format of a year entry: `year|midweekDay|midweekTime|weekendDay|weekendTime`, e.g.
 * `2027|4|18:30|6|09:30`.
 */
fun Map<Int, MeetingTimes>.encodeYearlyMeetingTimes(): List<String> = entries.sortedBy { it.key }.map { (year, t) ->
    "$year|${t.midweekWeekday}|${t.midweekTime}|${t.weekendWeekday}|${t.weekendTime}"
}

/** Faulty entries are skipped so that one damaged value does not make the whole congregation unreadable. */
fun List<String?>.decodeYearlyMeetingTimes(): Map<Int, MeetingTimes> = mapNotNull { entry ->
    runCatching {
        val parts = entry!!.split('|')
        require(parts.size == ENCODED_PART_COUNT)
        val part = parts.iterator()
        part.next().toInt() to MeetingTimes(
            midweekWeekday = part.next().toInt(),
            midweekTime = LocalTime.parse(part.next()),
            weekendWeekday = part.next().toInt(),
            weekendTime = LocalTime.parse(part.next()),
        ).also { require(it.midweekWeekday in WEEKDAYS && it.weekendWeekday in WEEKDAYS) }
    }.getOrNull()
}.toMap()
