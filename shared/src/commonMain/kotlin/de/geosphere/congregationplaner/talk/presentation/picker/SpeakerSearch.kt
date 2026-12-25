package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef

/** The input matches family or first name, ignoring case. */
internal fun List<MemberRef>.matching(query: String): List<MemberRef> {
    val text = query.trim().lowercase()
    return filter { member ->
        text.isEmpty() || member.lastName.lowercase().contains(text) || member.firstName.lowercase().contains(text)
    }
}

/** The input matches family name, first name or congregation, ignoring case. */
internal fun List<ExternalSpeaker>.matchingExternal(query: String): List<ExternalSpeaker> {
    val text = query.trim().lowercase()
    return filter { speaker ->
        text.isEmpty() ||
            speaker.lastName.lowercase().contains(text) ||
            speaker.firstName.lowercase().contains(text) ||
            speaker.congregationName.lowercase().contains(text)
    }
}
