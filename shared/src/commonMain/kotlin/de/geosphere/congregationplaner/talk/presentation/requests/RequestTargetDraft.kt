package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.schedule.withExternalSpeaker
import de.geosphere.congregationplaner.talk.presentation.schedule.withSpeaker
import de.geosphere.congregationplaner.talk.presentation.schedule.withTalk
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * The draft of a "request without day" for [target] (from "possible speakers" of the talk history). What can no longer
 * be found (deleted speaker, inactive talk) stays empty and is chosen in the dialog.
 */
internal fun draftFor(
    target: RequestTarget,
    speakers: List<Speaker>,
    externals: List<ExternalSpeaker>,
    talks: List<Talk>,
    today: LocalDate,
): TalkSlot {
    val base = TalkSlot(today, LocalTime(0, 0))
    val external = target.externalSpeakerId?.let { id -> externals.firstOrNull { it.id == id } }
    val member = target.memberId?.let { id -> speakers.firstOrNull { it.memberId == id } }
    val withSpeaker = when {
        external != null -> base.withExternalSpeaker(external)
        member != null -> base.withSpeaker(member) ?: base
        else -> base
    }
    return talks.firstOrNull { it.number == target.talkNumber }?.let(withSpeaker::withTalk) ?: withSpeaker
}
