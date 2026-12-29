package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_error_absent
import congregationplaner.shared.generated.resources.planning_error_chairman
import congregationplaner.shared.generated.resources.planning_error_congregation
import congregationplaner.shared.generated.resources.planning_error_contact
import congregationplaner.shared.generated.resources.planning_error_not_allowed
import congregationplaner.shared.generated.resources.planning_error_note
import congregationplaner.shared.generated.resources.planning_error_nothing_to_move
import congregationplaner.shared.generated.resources.planning_error_request
import congregationplaner.shared.generated.resources.planning_error_request_gone
import congregationplaner.shared.generated.resources.planning_error_same_day
import congregationplaner.shared.generated.resources.planning_error_same_person
import congregationplaner.shared.generated.resources.planning_error_slot_changed
import congregationplaner.shared.generated.resources.planning_error_speaker
import congregationplaner.shared.generated.resources.planning_error_talk
import congregationplaner.shared.generated.resources.planning_error_target_cancelled
import congregationplaner.shared.generated.resources.planning_error_target_taken
import congregationplaner.shared.generated.resources.planning_error_week_event
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import org.jetbrains.compose.resources.StringResource

/** The translated reason of a failure of the talk planning. */
@Suppress("CyclomaticComplexMethod") // one branch per failure, nothing to split
internal fun TalkScheduleException.uiText(): UiText = when (this) {
    is TalkScheduleException.NotAllowed -> UiText(Res.string.planning_error_not_allowed)
    is TalkScheduleException.PersonAbsent -> UiText(Res.string.planning_error_absent, listOf(name))
    is TalkScheduleException.InvalidWeekEvent ->
        UiText(Res.string.planning_error_week_event, listOf(TalkSlot.MAX_WEEK_EVENT_NAME_LENGTH))
    is TalkScheduleException.InvalidSpeaker -> UiText(
        Res.string.planning_error_speaker,
        listOf(TalkSlot.MAX_PERSON_NAME_LENGTH),
    )
    is TalkScheduleException.InvalidNote -> UiText(Res.string.planning_error_note, listOf(TalkSlot.MAX_NOTE_LENGTH))
    is TalkScheduleException.CongregationNotFound -> UiText(Res.string.planning_error_congregation)
    is TalkScheduleException.InvalidChairman -> UiText(
        Res.string.planning_error_chairman,
        listOf(TalkSlot.MAX_PERSON_NAME_LENGTH),
    )
    is TalkScheduleException.SpeakerIsChairman -> UiText(Res.string.planning_error_same_person)
    is TalkScheduleException.NothingToReassign -> UiText(Res.string.planning_error_nothing_to_move)
    is TalkScheduleException.TargetCancelled -> UiText(Res.string.planning_error_target_cancelled)
    is TalkScheduleException.SameDay -> UiText(Res.string.planning_error_same_day)
    is TalkScheduleException.InvalidRequest -> UiText(Res.string.planning_error_request)
    is TalkScheduleException.SlotChanged -> UiText(Res.string.planning_error_slot_changed)
    is TalkScheduleException.InvalidContactAttempt -> UiText(
        Res.string.planning_error_contact,
        listOf(SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH, SpeakerRequest.MAX_ATTEMPTS),
    )
    is TalkScheduleException.TargetTaken -> UiText(Res.string.planning_error_target_taken)
    is TalkScheduleException.RequestNotFound -> UiText(Res.string.planning_error_request_gone)
    is TalkScheduleException.InvalidTalk -> UiText(
        Res.string.planning_error_talk,
        listOf(TalkSlot.MAX_TALK_TITLE_LENGTH),
    )
}

/** As [uiText]; other failures keep their own message, or [fallback] if they have none. */
internal fun Throwable.errorText(fallback: StringResource): UiText =
    (this as? TalkScheduleException)?.uiText() ?: messageOr(fallback)
