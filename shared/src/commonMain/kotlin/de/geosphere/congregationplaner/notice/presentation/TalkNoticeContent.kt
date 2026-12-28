package de.geosphere.congregationplaner.notice.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.close
import congregationplaner.shared.generated.resources.notice_count
import congregationplaner.shared.generated.resources.notice_create
import congregationplaner.shared.generated.resources.notice_create_pdf
import congregationplaner.shared.generated.resources.notice_error
import congregationplaner.shared.generated.resources.notice_error_too_many
import congregationplaner.shared.generated.resources.notice_graphic
import congregationplaner.shared.generated.resources.notice_no_graphic
import congregationplaner.shared.generated.resources.notice_saved
import congregationplaner.shared.generated.resources.notice_start_date
import congregationplaner.shared.generated.resources.notice_title
import de.geosphere.congregationplaner.notice.domain.model.MAX_IMAGES
import de.geosphere.congregationplaner.notice.domain.model.NoticeImage
import de.geosphere.congregationplaner.notice.domain.model.TalkNoticeSettings
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.presentation.schedule.TalkDateInput
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Section "Aushang (PDF)": creating the notice and the congregation settings; planners on Android/desktop only. */
@Composable
internal fun TalkNoticeContent(state: TalkNoticeUiState, actions: TalkNoticeActions, modifier: Modifier = Modifier) {
    if (!state.canManage || !state.isAvailable) return
    Column(modifier.widthIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Text(stringResource(Res.string.notice_title), style = MaterialTheme.typography.titleMedium)
        CreateSection(state, actions)
        TalkNoticeSettingsContent(state, actions)
    }
    state.errorMessage?.let { message ->
        ConfirmBar(
            title = stringResource(Res.string.notice_error),
            message = message.resolve(),
            onConfirm = actions.onDismissError,
            onDismiss = actions.onDismissError,
            dismissText = null,
        )
    }
}

@Composable
private fun CreateSection(state: TalkNoticeUiState, actions: TalkNoticeActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.notice_create), style = MaterialTheme.typography.titleSmall)
        state.start?.let { TalkDateInput(it, stringResource(Res.string.notice_start_date), actions.onChangeStart) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.notice_count), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = actions.onDecreaseCount, enabled = state.canDecreaseCount) { Text("−") }
            Text(state.count.toString(), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = actions.onIncreaseCount, enabled = state.canIncreaseCount) { Text("+") }
        }
        Text(stringResource(Res.string.notice_graphic), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppFilterChip(
                selected = state.selectedImageId == null,
                onClick = { actions.onSelectImage(null) },
                label = { Text(stringResource(Res.string.notice_no_graphic)) },
            )
            state.images.forEach { image ->
                AppFilterChip(
                    selected = state.selectedImageId == image.id,
                    onClick = { actions.onSelectImage(image.id) },
                    label = { Text(image.name) },
                )
            }
        }
        PrimaryButton(
            stringResource(Res.string.notice_create_pdf),
            actions.onCreatePdf,
            Modifier.fillMaxWidth(),
            enabled = !state.isBusy && state.start != null,
        )
        state.savedFile?.let { file ->
            Text(stringResource(Res.string.notice_saved, file), style = MaterialTheme.typography.bodyMedium)
            SecondaryButton(stringResource(Res.string.close), actions.onDismissSaved, outlined = false)
        }
    }
}

private val previewImages = listOf(
    NoticeImage("a", "Saal", byteArrayOf(1)),
    NoticeImage("b", "Logo", byteArrayOf(2)),
)

private val previewPlanner = TalkNoticeUiState(
    canManage = true,
    isAvailable = true,
    settings = TalkNoticeSettings(title = "Zusammenkünfte für die Öffentlichkeit", defaultImageId = "a"),
    titleDraft = "Zusammenkünfte für die Öffentlichkeit",
    images = previewImages,
    start = LocalDate(2026, 12, 6),
    selectedImageId = "a",
)

@ThemePreviews
@Composable
private fun TalkNoticeContentPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        TalkNoticeContent(previewPlanner.copy(savedFile = "Aushang_2026-12-06.pdf"), TalkNoticeActions())
        TalkNoticeContent(
            previewPlanner.copy(images = emptyList(), selectedImageId = null, settings = TalkNoticeSettings()),
            TalkNoticeActions(),
        )
        TalkNoticeContent(previewPlanner.copy(isBusy = true), TalkNoticeActions())
    }
}

@ThemePreviews
@Composable
private fun TalkNoticeErrorPreview() = PreviewThemeWrapper {
    TalkNoticeContent(
        previewPlanner.copy(errorMessage = UiText(Res.string.notice_error_too_many, listOf(MAX_IMAGES))),
        TalkNoticeActions(),
    )
}

@ThemePreviews
@Composable
private fun TalkNoticeDeletePreview() = PreviewThemeWrapper {
    TalkNoticeContent(previewPlanner.copy(pendingDeleteImage = previewImages.first()), TalkNoticeActions())
}
