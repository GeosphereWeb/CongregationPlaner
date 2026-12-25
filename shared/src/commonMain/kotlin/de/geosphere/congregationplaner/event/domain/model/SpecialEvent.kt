package de.geosphere.congregationplaner.event.domain.model

import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import kotlinx.datetime.LocalDate

/**
 * A special event of the congregation from `…/congregation/{id}/events/{id}` (ADR-0033): one or several days, visible
 * to the groups in [audience]. One-day events have [endDate] equal to [startDate]. [eventTypeId] optionally refers to
 * an event type of the congregation (ADR-0036), which provides the icon.
 */
data class SpecialEvent(
    val id: String = "",
    val title: String = "",
    val startDate: LocalDate,
    val endDate: LocalDate = startDate,
    val audience: Set<EventAudience> = setOf(EventAudience.ALL),
    val eventTypeId: String? = null,
) {
    val isSingleDay: Boolean get() = startDate == endDate

    companion object {
        const val MAX_TITLE_LENGTH = 100
    }
}

/** Values of the Firestore field `audience`: the groups an event is addressed to. */
enum class EventAudience(val label: String) {
    ALL("Alle"),
    BROTHERS("Brüder"),
    SISTERS("Schwestern"),
    ELDERS("Älteste"),
    MINISTERIAL_SERVANTS("Dienstamtgehilfen"),
    ;

    companion object {
        /** Unknown values are ignored (deny by default). */
        fun fromValues(values: Iterable<String?>): Set<EventAudience> =
            values.mapNotNull { value -> entries.firstOrNull { it.name == value } }.toSet()
    }
}

/** The groups of a member; corresponds to `eventGroups()` in the security rules. */
fun MemberProfile.eventGroups(): Set<EventAudience> = buildSet {
    add(EventAudience.ALL)
    if (isBrother) add(EventAudience.BROTHERS)
    if (isSister) add(EventAudience.SISTERS)
    if (isBrother && appointment == Appointment.ELDER) add(EventAudience.ELDERS)
    if (isBrother && appointment == Appointment.MINISTERIAL_SERVANT) add(EventAudience.MINISTERIAL_SERVANTS)
}

/** Domain errors when maintaining the events; the messages are shown directly in the UI. */
sealed class SpecialEventException(message: String) : Exception(message) {
    class NotAllowed : SpecialEventException("Dafür fehlt dir die Berechtigung.")

    class InvalidTitle :
        SpecialEventException("Bitte gib einen Titel mit höchstens ${SpecialEvent.MAX_TITLE_LENGTH} Zeichen ein.")

    class InvalidDates : SpecialEventException("Das Ende darf nicht vor dem Beginn liegen.")

    class MissingAudience : SpecialEventException("Bitte wähle aus, wer das Ereignis sehen soll.")
}
