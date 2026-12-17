package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.StepState
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.openStep
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.talk.presentation.common.weekdayShortName
import de.geosphere.congregationplaner.ui.list.CardHighlight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Name eines Schritts auf der Karte. */
internal fun stepLabel(step: RequestStep): String = when (step) {
    RequestStep.CONTACTED -> "Kontaktiert"
    RequestStep.DATE_ASSIGNED -> "Termin zugewiesen"
    RequestStep.CONFIRMED -> "Bestätigt"
}

/**
 * Die kleine Zeile unter einem Schritt, z. B. „Anruf 15.12.“, „So 17.01.“, „2 Versuche“ oder „offen“; `null`, wenn
 * nichts darunter steht („Bestätigt“, solange ein anderer Schritt offen ist).
 */
internal fun stepDetail(open: OpenRequest, state: StepState): String? = when (state.step) {
    RequestStep.CONTACTED -> {
        val reached = open.request.reachedAttempt
        val count = open.request.contactAttempts.size
        when {
            state.done && reached != null -> "${reached.kind.label} ${reached.date.shortText()}"
            count == 1 -> "1 Versuch"
            count > 1 -> "$count Versuche"
            else -> OPEN
        }
    }
    RequestStep.DATE_ASSIGNED -> open.slot?.takeIf {
        state.done
    }?.let { "${it.date.weekdayShortName()} ${it.date.shortText()}" }
        ?: OPEN
    RequestStep.CONFIRMED -> OPEN.takeIf { open.openStep == RequestStep.CONFIRMED }
}

/** Versammlung und Beginn, z. B. „Bad Wiessee · seit 29.11.“. */
internal fun requestSubtitle(open: OpenRequest): String {
    val since = "seit ${open.request.createdOn.shortText()}"
    val congregation = open.slot?.speakerCongregation ?: open.request.speakerCongregation
    return if (congregation.isNullOrBlank()) since else "$congregation · $since"
}

/** Ein Eintrag im Verlauf, z. B. „15.12. · Anruf · nicht erreicht“. */
internal fun attemptLine(attempt: ContactAttempt): String =
    "${attempt.date.shortText()} · ${attempt.kind.label} · ${attempt.result.label.lowercase()}"

/** Hinweis nach „Zugesagt“, z. B. „Huber, Stefan bestätigt für So, 17.01.“. */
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
 * Hervorhebung einer Karte: die Erinnerung ist fällig, der Tag ist vorbei oder – ohne eigene Erinnerung – liegt der
 * letzte Kontakt [SpeakerRequest.FOLLOW_UP_DAYS] Tage zurück.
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

private const val OPEN = "offen"

private fun LocalDate.shortText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}."
