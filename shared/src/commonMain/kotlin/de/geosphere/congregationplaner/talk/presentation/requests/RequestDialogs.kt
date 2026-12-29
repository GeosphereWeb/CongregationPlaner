package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.picker_choose_talk
import congregationplaner.shared.generated.resources.planning_choose_speaker
import congregationplaner.shared.generated.resources.planning_delete
import congregationplaner.shared.generated.resources.request_decline_title
import congregationplaner.shared.generated.resources.request_error_save
import congregationplaner.shared.generated.resources.request_no_speaker_chosen
import congregationplaner.shared.generated.resources.request_note_label
import congregationplaner.shared.generated.resources.request_revert
import congregationplaner.shared.generated.resources.request_talk_open
import congregationplaner.shared.generated.resources.request_without_day
import congregationplaner.shared.generated.resources.save
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.picker.SpeakerActions
import de.geosphere.congregationplaner.talk.presentation.picker.SpeakerPickerDialog
import de.geosphere.congregationplaner.talk.presentation.picker.TalkPickerDialog
import de.geosphere.congregationplaner.talk.presentation.schedule.slotSpeakerText
import de.geosphere.congregationplaner.talk.presentation.schedule.slotTalkText
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** The dialog that is open in the state. */
@Composable
internal fun RequestDialogs(state: SpeakerRequestsUiState, actions: SpeakerRequestsActions) {
    val error = state.errorMessage?.resolve()
    when (val dialog = state.dialog) {
        is RequestDialog.Contact ->
            ContactAttemptPage(
                ContactPageState(
                    subtitle = state.contactSubject?.let { contactSubtitle(it).resolve() },
                    history = attemptHistory(dialog.request),
                    form = dialog.form,
                    isSaving = state.isSaving,
                    error = error,
                ),
                actions,
            )
        is RequestDialog.Assign ->
            AssignDayDialog(
                state.assignableSlots,
                state.today,
                error,
                actions.onPickDay,
                actions.onDismissDialog,
                onDismissError = actions.onDismissError,
            )
        is RequestDialog.Decline -> DeclineDialog(dialog, actions.onConfirmDecline, actions.onDismissDialog)
        is RequestDialog.RevertStep -> ConfirmBar(
            title = revertTitle(dialog.step).resolve(),
            message = revertMessage(dialog.open, dialog.step)?.resolve().orEmpty(),
            confirmText = stringResource(Res.string.request_revert),
            onConfirm = actions.onConfirmRevert,
            onDismiss = actions.onDismissDialog,
        )
        is RequestDialog.Defer -> DeferRequestPage(dialog, state.isSaving, error, actions)
        is RequestDialog.New -> NewRequestDialog(dialog, state, actions)
        null -> Unit
    }
}

@Composable
private fun DeclineDialog(dialog: RequestDialog.Decline, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmBar(
        title = stringResource(Res.string.request_decline_title),
        message = declineQuestion(dialog.open).resolve(),
        confirmText = stringResource(Res.string.planning_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDangerous = true,
    )
}

@Composable
private fun NewRequestDialog(
    dialog: RequestDialog.New,
    state: SpeakerRequestsUiState,
    actions: SpeakerRequestsActions,
) {
    var showSpeakerPicker by remember { mutableStateOf(false) }
    var showTalkPicker by remember { mutableStateOf(false) }
    SidePage(
        title = stringResource(Res.string.request_without_day),
        onDismiss = actions.onDismissDialog,
        enabled = !state.isSaving,
        errorMessage = state.errorMessage?.resolve(),
        onDismissError = actions.onDismissError,
        hasUnsavedChanges = dialog.isDirty,
        actions = {
            PageCancelButton(onClick = actions.onDismissDialog)
            PageConfirmButton(stringResource(Res.string.save), onClick = actions.onSaveNew, enabled = !state.isSaving)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(slotSpeakerText(dialog.draft) ?: stringResource(Res.string.request_no_speaker_chosen))
            state.draftDeferred?.let { Text(deferredHint(it).resolve(), color = NightColors.Gold) }
            TextButton(onClick = {
                showSpeakerPicker = true
            }) { Text(stringResource(Res.string.planning_choose_speaker)) }
            Text(slotTalkText(dialog.draft) ?: stringResource(Res.string.request_talk_open))
            TextButton(onClick = { showTalkPicker = true }) { Text(stringResource(Res.string.picker_choose_talk)) }
            OutlinedTextField(
                value = dialog.note,
                onValueChange = actions.onNoteChange,
                label = { Text(stringResource(Res.string.request_note_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (showSpeakerPicker) {
        SpeakerPickerDialog(
            members = state.speakers,
            externalSpeakers = state.externalSpeakers,
            canViewMembers = state.canEdit,
            actions = SpeakerActions(
                onSelectMember = { actions.onSelectSpeaker(it).also { showSpeakerPicker = false } },
                onSelectExternal = { actions.onSelectExternal(it).also { showSpeakerPicker = false } },
                onFreeSpeaker = { actions.onFreeSpeaker(it).also { showSpeakerPicker = false } },
            ),
            onDismiss = { showSpeakerPicker = false },
            initialQuery = dialog.draft.freeSpeakerName.orEmpty(),
        )
    }
    if (showTalkPicker) {
        TalkPickerDialog(
            talks = state.talks,
            date = state.today,
            onSelect = { actions.onSelectTalk(it).also { showTalkPicker = false } },
            onDismiss = { showTalkPicker = false },
            initialQuery = dialog.draft.freeTalkTitle,
            onFreeEntry = { actions.onFreeTalk(it).also { showTalkPicker = false } },
        )
    }
}

@ThemePreviews
@Composable
private fun NewRequestDeferredSpeakerPreview() = PreviewThemeWrapper {
    val draft = TalkSlot(previewState.today, LocalTime(0, 0), speakerLastName = "Huber", speakerFirstName = "")
    val deferred = SpeakerRequest(
        "d1",
        previewState.today,
        speakerLastName = "Huber",
        deferredOn = previewState.today,
        note = "Ab Sommer",
    )
    RequestDialogs(
        previewState.copy(
            items = listOf(OpenRequest(deferred, slot = null, needsFollowUp = false, datePassed = false)),
            dialog = RequestDialog.New(draft),
        ),
        SpeakerRequestsActions(),
    )
}

private val previewState = SpeakerRequestsUiState(
    today = LocalDate(2026, 11, 24),
    canEdit = true,
    isLoading = false,
    allSlots = listOf(TalkSlot(LocalDate(2026, 12, 13), LocalTime(10, 0))),
    speakers = listOf(Speaker("m1", "Muster", "Max")),
    externalSpeakers = listOf(ExternalSpeaker("e1", "Extern", "Eva", "Nord")),
    talks = listOf(Talk(12, "Der Weg zum Glück")),
)

@ThemePreviews
@Composable
private fun AssignDayDialogPreview() = PreviewThemeWrapper {
    val dialog = RequestDialog.Assign(SpeakerRequest("u1", previewState.today))
    RequestDialogs(previewState.copy(dialog = dialog), SpeakerRequestsActions())
}

@ThemePreviews
@Composable
private fun DeclineDialogPreview() = PreviewThemeWrapper {
    val slot = TalkSlot(LocalDate(2026, 12, 6), LocalTime(10, 0), speakerLastName = "Muster", requestId = "r1")
    val open = OpenRequest(SpeakerRequest("r1", previewState.today), slot, needsFollowUp = false, datePassed = false)
    RequestDialogs(previewState.copy(dialog = RequestDialog.Decline(open)), SpeakerRequestsActions())
}

@ThemePreviews
@Composable
private fun RevertStepDialogPreview() = PreviewThemeWrapper {
    val slot = TalkSlot(LocalDate(2026, 12, 6), LocalTime(10, 0), speakerLastName = "Muster", requestId = "r1")
    val open = OpenRequest(SpeakerRequest("r1", previewState.today), slot, needsFollowUp = false, datePassed = false)
    RequestDialogs(
        previewState.copy(dialog = RequestDialog.RevertStep(open, RequestStep.DATE_ASSIGNED)),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun NewRequestDialogPreview() = PreviewThemeWrapper {
    val draft = TalkSlot(previewState.today, LocalTime(0, 0), speakerLastName = "Huber (Nord)", speakerFirstName = "")
    RequestDialogs(
        previewState.copy(
            dialog = RequestDialog.New(draft, "Frühjahr"),
            errorMessage = UiText(Res.string.request_error_save),
        ),
        SpeakerRequestsActions(),
    )
}
