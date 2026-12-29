package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.request_decline_question
import congregationplaner.shared.generated.resources.request_decline_question_day
import congregationplaner.shared.generated.resources.request_deferred_since
import congregationplaner.shared.generated.resources.request_no_speaker
import congregationplaner.shared.generated.resources.request_remind_on_date
import congregationplaner.shared.generated.resources.request_since
import congregationplaner.shared.generated.resources.request_the_speaker_object
import congregationplaner.shared.generated.resources.request_three_parts
import congregationplaner.shared.generated.resources.request_two_parts
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.inlineTextRes
import de.geosphere.congregationplaner.talk.presentation.common.textRes
import de.geosphere.congregationplaner.ui.list.CardHighlight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Congregation and start, e.g. „Bad Wiessee · seit 29.11.“. */
internal fun requestSubtitle(open: OpenRequest): UiText {
    // A request set aside shows why and until when.
    val since = if (open.isDeferred) {
        deferredHint(open.request)
    } else {
        UiText(Res.string.request_since, listOf(open.request.createdOn.shortText()))
    }
    val congregation = open.slot?.speakerCongregation ?: open.request.speakerCongregation
    return if (congregation.isNullOrBlank()) {
        since
    } else {
        UiText(
            Res.string.request_two_parts,
            listOf(congregation, since),
        )
    }
}

/** One history entry, e.g. „15.12. · Anruf · nicht erreicht“. */
internal fun attemptLine(attempt: ContactAttempt): UiText = UiText(
    Res.string.request_three_parts,
    listOf(attempt.date.shortText(), UiText(attempt.kind.textRes), UiText(attempt.result.inlineTextRes)),
)

/** The history on the contact page, newest attempt first. */
internal fun attemptHistory(request: SpeakerRequest): List<ContactAttempt> =
    request.contactAttempts.sortedByDescending { it.date }

/** Subtitle of the contact page, e.g. „Burger, Marc · Bad Wiessee“. */
internal fun contactSubtitle(open: OpenRequest): UiText {
    val name: Any = open.speakerDisplayName ?: UiText(Res.string.request_no_speaker)
    val congregation = open.slot?.speakerCongregation ?: open.request.speakerCongregation
    return if (congregation.isNullOrBlank()) {
        UiText(Res.string.raw_text, listOf(name))
    } else {
        UiText(Res.string.request_two_parts, listOf(name, congregation))
    }
}

/** The draft from the dialog "request without day" as request; saving assigns the ID. */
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
 * [SpeakerRequest.FOLLOW_UP_DAYS] days ago. A card the user jumped to ([focused]) shows as info instead.
 */
internal fun requestHighlight(open: OpenRequest, focused: Boolean = false): CardHighlight {
    if (focused) return CardHighlight.Info
    val followUp = open.needsFollowUp && open.request.remindOn == null
    return if (open.reminderDue || open.datePassed || followUp) CardHighlight.Warning else CardHighlight.None
}

/** Confirmation before declining; with a day it becomes free again. */
internal fun declineQuestion(open: OpenRequest): UiText {
    val name: Any = open.speakerDisplayName ?: UiText(Res.string.request_the_speaker_object)
    val slot = open.slot ?: return UiText(Res.string.request_decline_question, listOf(name))
    return UiText(Res.string.request_decline_question_day, listOf(name, slot.date))
}

/** Hint on a chosen speaker who was set aside: since when, reminder and note, missing parts left out. */
internal fun deferredHint(request: SpeakerRequest): UiText {
    val parts = listOfNotNull(
        UiText(Res.string.request_deferred_since, listOf(requireNotNull(request.deferredOn))),
        request.remindOn?.let { UiText(Res.string.request_remind_on_date, listOf(it)) },
        request.note,
    )
    return when (parts.size) {
        1 -> parts.first() as UiText
        2 -> UiText(Res.string.request_two_parts, parts)
        else -> UiText(Res.string.request_three_parts, parts)
    }
}

/** The note of a contact attempt, cut to [SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH] characters. */
internal fun limitAttemptNote(text: String): String = text.take(SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH)

internal fun LocalDate.shortText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}."
