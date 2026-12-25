package de.geosphere.congregationplaner.home.presentation

import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import kotlinx.datetime.LocalDate

/** Where a tap on an event of the home page leads. */
internal sealed interface HomeEventTarget {
    /** The weekend planning, at the slot on [date]. */
    data class ScheduleDate(val date: LocalDate) : HomeEventTarget

    /** An area of the congregation, e.g. the maintenance of special events. */
    data class Section(val section: CongregationSection) : HomeEventTarget
}

/**
 * Where a tap on an event leads: a slot to its day in the weekend planning, an admin event to its maintenance;
 * `null` if the user does not see the area.
 */
internal fun homeEventTarget(event: HomeEvent, sections: List<CongregationSection>): HomeEventTarget? = when {
    !event.fromSchedule -> CongregationSection.SPECIAL_EVENTS.takeIf { it in sections }?.let(HomeEventTarget::Section)
    CongregationSection.WEEKEND_TALKS in sections -> HomeEventTarget.ScheduleDate(event.startDate)
    else -> null
}

/**
 * Where a tap on the year card jumps to: the first gap, otherwise the beginning of another year; in the current year
 * without a gap `null` (then the planning shows the next slot as usual).
 */
internal fun TalkYearSummary.scheduleTarget(today: LocalDate): LocalDate? =
    openDates.firstOrNull() ?: LocalDate(year, 1, 1).takeIf { year != today.year }
