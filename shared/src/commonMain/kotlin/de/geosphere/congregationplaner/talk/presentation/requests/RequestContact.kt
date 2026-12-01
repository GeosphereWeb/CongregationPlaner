package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.presentation.schedule.slotContact

/** Wie sich der Redner einer Anfrage erreichen lässt: vom Termin, ohne Tag von der Anfrage selbst. */
internal fun requestContact(
    open: OpenRequest,
    speakers: List<Speaker>,
    externalSpeakers: List<ExternalSpeaker>,
): SpeakerContact? = slotContact(open.slot ?: open.request.asSlotFields, speakers, externalSpeakers)

/**
 * Der externe Redner der Anfrage, dessen Eintrag die Rednerliste zum Bearbeiten öffnen kann; eigene Mitglieder und frei
 * eingetragene Redner stehen dort nicht.
 */
internal fun requestDirectorySpeakerId(open: OpenRequest): String? =
    (open.slot ?: open.request.asSlotFields).externalSpeakerId
