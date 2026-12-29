package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/** The requests set aside for the speaker of [this] slot. Own members and directory speakers match by ID, freely
 * entered speakers by their name.
 */
fun TalkSlot.deferredRequestsOf(requests: List<SpeakerRequest>): List<SpeakerRequest> =
    requests.filter { it.deferredOn != null && it.id != requestId && it.isSpeakerOf(this) }

/** The latest request set aside for the speaker of [slot]; `null` if there is none. */
fun deferredRequestFor(slot: TalkSlot, requests: List<SpeakerRequest>): SpeakerRequest? =
    slot.deferredRequestsOf(requests).maxByOrNull { it.deferredOn!! }

/**
 * Saving [this] slot settles the deferral of its speaker: the speaker is newly entered on a day from [today] on.
 * Editing a slot that already had the speaker, or a past day, keeps the request.
 */
fun TalkSlot.replacesDeferredRequests(original: TalkSlot?, today: LocalDate): Boolean =
    date >= today && !talkCancelled && hasSpeaker && (original == null || !original.sameSpeakerAs(this))

private fun SpeakerRequest.isSpeakerOf(slot: TalkSlot): Boolean = when {
    slot.speakerMemberId != null -> speakerMemberId == slot.speakerMemberId
    slot.externalSpeakerId != null -> externalSpeakerId == slot.externalSpeakerId
    else ->
        speakerMemberId == null &&
            externalSpeakerId == null &&
            slot.speakerLastName != null &&
            sameName(speakerLastName, slot.speakerLastName) &&
            sameName(speakerFirstName, slot.speakerFirstName)
}

private fun sameName(first: String?, second: String?): Boolean =
    first.orEmpty().trim().equals(second.orEmpty().trim(), ignoreCase = true)
