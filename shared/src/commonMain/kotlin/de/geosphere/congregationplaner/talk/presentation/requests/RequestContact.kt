package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.presentation.schedule.slotContact

/** How the speaker of a request can be reached: from the slot, without day from the request itself. */
internal fun requestContact(
    open: OpenRequest,
    speakers: List<Speaker>,
    externalSpeakers: List<ExternalSpeaker>,
): SpeakerContact? = slotContact(open.slot ?: open.request.asSlotFields, speakers, externalSpeakers)

/**
 * The external speaker of the request whose entry the speaker list can open for editing; own members and freely entered
 * speakers are not there.
 */
internal fun requestDirectorySpeakerId(open: OpenRequest): String? =
    (open.slot ?: open.request.asSlotFields).externalSpeakerId
