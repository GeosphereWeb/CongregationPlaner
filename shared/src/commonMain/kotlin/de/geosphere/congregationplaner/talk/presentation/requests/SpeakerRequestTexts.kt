package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.talk.presentation.common.weekdayShortName
import de.geosphere.congregationplaner.ui.list.CardHighlight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Congregation and start, e.g. „Bad Wiessee · seit 29.11.“. */
internal fun requestSubtitle(open: OpenRequest): String {
    val since = "seit ${open.request.createdOn.shortText()}"
    val congregation = open.slot?.speakerCongregation ?: open.request.speakerCongregation
    return if (congregation.isNullOrBlank()) since else "$congregation · $since"
}

/** One history entry, e.g. „15.12. · Anruf · nicht erreicht“. */
internal fun attemptLine(attempt: ContactAttempt): String =
    "${attempt.date.shortText()} · ${attempt.kind.label} · ${attempt.result.label.lowercase()}"

/** The history on the contact page, newest attempt first. */
internal fun attemptHistory(request: SpeakerRequest): List<ContactAttempt> =
    request.contactAttempts.sortedByDescending { it.date }

/** Subtitle of the contact page, e.g. „Burger, Marc · Bad Wiessee“. */
internal fun contactSubtitle(open: OpenRequest): String {
    val name = open.speakerDisplayName ?: "Ohne Redner"
    val congregation = open.slot?.speakerCongregation ?: open.request.speakerCongregation
    return if (congregation.isNullOrBlank()) name else "$name · $congregation"
}

/** Message after accepting, e.g. „Huber, Stefan bestätigt für So, 17.01.“. */
internal fun acceptedText(open: OpenRequest): String {
    val name = open.speakerDisplayName ?: "Der Redner"
    val day = open.slot?.date?.let { " für ${it.weekdayShortName()}, ${it.shortText()}" }.orEmpty()
    return "$name bestätigt$day"
}

/** Der Entwurf aus dem Dialog „Anfrage ohne Tag“ als Anfrage; die ID vergibt das Speichern. */
internal fun requestFromDraft(draft: TalkSlot, note: String, today: LocalDate): SpeakerRequest = SpeakerRequest(
    id = "",
    createdOn = today,
    note = note.ifBlank { null },
    speakerMemberId = draft.speakerMemberId,
    speakerLastName = draft.speakerLastName,
    speakerFirstName = draft.speakerFirstName,
    externalSpeakerId = draft.externalSpeakerId,
    speakerCongregation = draft.speakerCongregation,
    talkNumber = draft.talkNumber,
    talkTitle = draft.talkTitle,
)

/**
 * Card highlight: the reminder is due, the day has passed or, without a reminder of its own, the last contact is
 * [SpeakerRequest.FOLLOW_UP_DAYS] days ago.
 */
internal fun requestHighlight(open: OpenRequest): CardHighlight {
    val followUp = open.needsFollowUp && open.request.remindOn == null
    return if (open.reminderDue || open.datePassed || followUp) CardHighlight.Warning else CardHighlight.None
}

/** Rückfrage vor der Absage; mit Tag wird dieser wieder frei. */
internal fun declineQuestion(open: OpenRequest): String {
    val name = open.speakerDisplayName ?: "dem Redner"
    val day = open.slot?.let { " Der Tag ${it.date.toDisplayText()} wird wieder frei." }.orEmpty()
    return "Die Anfrage bei $name wird mit allen Kontaktversuchen gelöscht.$day"
}

/** Die Notiz eines Kontaktversuchs, gekürzt auf [SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH] Zeichen. */
internal fun limitAttemptNote(text: String): String = text.take(SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH)

private fun LocalDate.shortText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}."
