package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_accepted
import congregationplaner.shared.generated.resources.request_accepted_for
import congregationplaner.shared.generated.resources.request_day_short
import congregationplaner.shared.generated.resources.request_no_speaker
import congregationplaner.shared.generated.resources.request_revert_contacted
import congregationplaner.shared.generated.resources.request_revert_date
import congregationplaner.shared.generated.resources.request_revert_title
import congregationplaner.shared.generated.resources.request_the_day
import congregationplaner.shared.generated.resources.request_the_speaker_subject
import congregationplaner.shared.generated.resources.request_undo_contacted
import congregationplaner.shared.generated.resources.request_undo_date
import de.geosphere.congregationplaner.presentation.text.ShortWeekday
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import kotlinx.datetime.LocalDate

/** Message after accepting, e.g. „Huber, Stefan bestätigt für So, 17.01.“. */
internal fun acceptedText(open: OpenRequest): UiText {
    val name: Any = open.speakerDisplayName ?: UiText(Res.string.request_the_speaker_subject)
    val date = open.slot?.date ?: return UiText(Res.string.request_accepted, listOf(name))
    return UiText(Res.string.request_accepted_for, listOf(name, date.shortDayText()))
}

/** Title of the question before taking a step back. */
internal fun revertTitle(step: RequestStep): UiText =
    UiText(Res.string.request_revert_title, listOf(UiText(stepLabel(step))))

/** What taking [step] back does; `null` for a step that cannot be taken back. */
internal fun revertMessage(open: OpenRequest, step: RequestStep): UiText? = when (step) {
    RequestStep.CONTACTED -> UiText(Res.string.request_revert_contacted)
    RequestStep.DATE_ASSIGNED -> UiText(Res.string.request_revert_date, listOf(open.dayText()))
    RequestStep.CONFIRMED -> null
}

/** The snackbar message for [undo]. */
internal fun undoText(undo: RequestUndo): UiText = when (undo) {
    is RequestUndo.Accepted -> acceptedText(undo.open)
    is RequestUndo.ContactReverted -> UiText(
        Res.string.request_undo_contacted,
        listOf(UiText(stepLabel(RequestStep.CONTACTED)), undo.open.nameOrDefault()),
    )
    is RequestUndo.DateReleased ->
        UiText(Res.string.request_undo_date, listOf(undo.open.nameOrDefault(), undo.open.dayText()))
}

private fun OpenRequest.nameOrDefault(): Any = speakerDisplayName ?: UiText(Res.string.request_no_speaker)

private fun OpenRequest.dayText(): UiText = slot?.date?.shortDayText() ?: UiText(Res.string.request_the_day)

private fun LocalDate.shortDayText(): UiText =
    UiText(Res.string.request_day_short, listOf(ShortWeekday(this), shortText()))
