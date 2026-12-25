package de.geosphere.congregationplaner.home.domain.model

import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate

/**
 * What the home page shows. `null` means: the user may not see the block, so the data was not queried either (the
 * rules would deny it).
 *
 * @param talk Block for talk planners.
 * @param pendingApprovals Number of members with an account waiting for approval (block for congregation admins).
 * @param events "Special events": the upcoming events for the member's groups and the slots with a week event within
 *   the period of the congregation (ADR-0037), sorted by start.
 */
data class HomeSummary(
    val talk: TalkSummary? = null,
    val pendingApprovals: Int? = null,
    val events: List<HomeEvent> = emptyList(),
)

/**
 * An entry under "special events": an event of the congregation admin or ([fromSchedule]) a slot of the talk planning
 * with a week event. [icon] is the resource name of the icon of the event type (ADR-0036).
 */
data class HomeEvent(
    val title: String,
    val startDate: LocalDate,
    val endDate: LocalDate = startDate,
    val icon: String? = null,
    val fromSchedule: Boolean = false,
) {
    val isSingleDay: Boolean get() = startDate == endDate
}

/** Merges both sources; title and icon of a slot come from its event type, otherwise from the slot. */
internal fun homeEvents(events: List<SpecialEvent>, slots: List<TalkSlot>, types: List<EventType>): List<HomeEvent> {
    val byId = types.associateBy { it.id }
    val special = events.map { HomeEvent(it.title, it.startDate, it.endDate, it.eventTypeId?.let(byId::get)?.icon) }
    val schedule = slots.map { slot ->
        val type = slot.weekEventId?.let(byId::get)
        HomeEvent(type?.name ?: slot.weekEventName.orEmpty(), slot.date, icon = type?.icon, fromSchedule = true)
    }
    return (special + schedule).sortedWith(compareBy<HomeEvent> { it.startDate }.thenBy { it.title.lowercase() })
}

/**
 * @param nextSlot The first slot from today on at which a talk takes place; `null` if there is none.
 * @param years The open weekends in the current and the following year (CP-216).
 * @param asHelper `true` if the user only sees as talk planning helper and does not plan themselves.
 */
data class TalkSummary(
    val nextSlot: TalkSlot? = null,
    val years: List<TalkYearSummary> = emptyList(),
    val asHelper: Boolean = false,
)

/**
 * @param openDates The slots of the year from today on that lack a talk or a speaker or are requested, ascending by
 *   date. Cancelled slots do not count.
 * @param hasSlots `false` while no slots have been created for the year yet.
 */
data class TalkYearSummary(val year: Int, val openDates: List<LocalDate> = emptyList(), val hasSlots: Boolean = false)
