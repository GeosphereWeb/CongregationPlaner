package de.geosphere.congregationplaner.event.domain.model

/**
 * An event type of the congregation from `…/congregation/{id}/eventTypes/{id}` (ADR-0036), e.g. "Kreiskongress".
 * Slots and special events refer to it by [id]. [icon] is the name of an icon resource such as `ic_cp_arena_duo`; the
 * week events of the country serve as template.
 */
data class EventType(
    val id: String = "",
    val name: String = "",
    val cancelsTalk: Boolean = false,
    val icon: String = DEFAULT_ICON,
) {
    companion object {
        const val MAX_NAME_LENGTH = 100
        const val DEFAULT_ICON = "ic_cp_square"

        /** As in the Firestore rules: only icons of the app set. */
        val ICON_PATTERN = Regex("^ic_cp_[a-z0-9_]{1,93}$")
    }
}

/** Domain errors when maintaining the event types; the messages are shown directly in the UI. */
sealed class EventTypeException(message: String) : Exception(message) {
    class NotAllowed : EventTypeException("Dafür fehlt dir die Berechtigung.")

    class InvalidName :
        EventTypeException("Bitte gib einen Namen mit höchstens ${EventType.MAX_NAME_LENGTH} Zeichen ein.")

    class InvalidIcon : EventTypeException("Das gewählte Icon ist ungültig.")
}
