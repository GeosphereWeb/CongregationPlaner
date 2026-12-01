package de.geosphere.congregationplaner.home.presentation

import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import kotlinx.datetime.LocalDate

/** Wohin ein Tipp auf ein Ereignis der Startseite führt. */
internal sealed interface HomeEventTarget {
    /** Die Planung am Wochenende, beim Termin am [date]. */
    data class ScheduleDate(val date: LocalDate) : HomeEventTarget

    /** Ein Bereich der Versammlung, z. B. die Pflege der besonderen Ereignisse. */
    data class Section(val section: CongregationSection) : HomeEventTarget
}

/**
 * Wohin ein Tipp auf ein Ereignis führt: ein Termin zu seinem Tag in der Planung am Wochenende, ein Ereignis des Admins
 * in dessen Pflege; `null`, wenn der Nutzer den Bereich nicht sieht.
 */
internal fun homeEventTarget(event: HomeEvent, sections: List<CongregationSection>): HomeEventTarget? = when {
    !event.fromSchedule -> CongregationSection.SPECIAL_EVENTS.takeIf { it in sections }?.let(HomeEventTarget::Section)
    CongregationSection.WEEKEND_TALKS in sections -> HomeEventTarget.ScheduleDate(event.startDate)
    else -> null
}
