package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_defer
import congregationplaner.shared.generated.resources.request_defer_frees_day
import congregationplaner.shared.generated.resources.request_note_label
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** Sets a request aside: note, optional reminder and the hint that its day becomes free. */
@Composable
internal fun DeferRequestPage(
    dialog: RequestDialog.Defer,
    isSaving: Boolean,
    error: String?,
    actions: SpeakerRequestsActions,
) {
    SidePage(
        title = stringResource(Res.string.request_defer),
        onDismiss = actions.onDismissDialog,
        enabled = !isSaving,
        errorMessage = error,
        onDismissError = actions.onDismissError,
        hasUnsavedChanges = dialog.isDirty,
        actions = {
            PageCancelButton(onClick = actions.onDismissDialog)
            PageConfirmButton(
                stringResource(Res.string.request_defer),
                onClick = actions.onConfirmDefer,
                enabled = !isSaving,
            )
        },
    ) {
        // The keyboard takes half the screen; the reminder below the note must stay reachable.
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            dialog.open.slot?.let {
                Text(UiText(Res.string.request_defer_frees_day, listOf(it.date)).resolve())
            }
            OutlinedTextField(
                value = dialog.note,
                onValueChange = actions.onDeferNoteChange,
                label = { Text(stringResource(Res.string.request_note_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            ReminderInput(dialog.remindOn, actions.onDeferReminderChange)
        }
    }
}

private val previewRequest = SpeakerRequest("r1", LocalDate(2026, 11, 29), speakerLastName = "Huber")

private val previewReminder = LocalDate(2027, 6, 1)

private fun previewDialog(slot: TalkSlot?) = RequestDialog.Defer(
    OpenRequest(previewRequest, slot, needsFollowUp = false, datePassed = false),
    note = "Ab Sommer wieder",
    remindOn = previewReminder,
)

@ThemePreviews
@Composable
private fun DeferRequestPageWithDayPreview() = PreviewThemeWrapper {
    DeferRequestPage(
        previewDialog(TalkSlot(LocalDate(2027, 1, 10), LocalTime(10, 0), requestId = "r1")),
        isSaving = false,
        error = null,
        actions = SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun DeferRequestPageWithoutDayPreview() = PreviewThemeWrapper {
    DeferRequestPage(previewDialog(null), isSaving = false, error = null, actions = SpeakerRequestsActions())
}
