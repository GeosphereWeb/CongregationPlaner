package de.geosphere.congregationplaner.talk.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_pause_end_before_start
import congregationplaner.shared.generated.resources.catalog_pause_from
import congregationplaner.shared.generated.resources.catalog_pause_hint
import congregationplaner.shared.generated.resources.catalog_pause_title
import congregationplaner.shared.generated.resources.catalog_pause_to
import congregationplaner.shared.generated.resources.close
import congregationplaner.shared.generated.resources.save
import de.geosphere.congregationplaner.talk.presentation.reference.OptionalDate
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The "pause" page: optional "inactive from" and "inactive until"; without a date the talk stays inactive permanently.
 */
@Composable
internal fun TalkPausePage(
    editor: TalkPauseEditor,
    today: LocalDate,
    actions: TalkPauseActions,
    errorMessage: String? = null,
) {
    SidePage(
        title = stringResource(Res.string.catalog_pause_title, editor.number),
        onDismiss = actions.onClose,
        errorMessage = errorMessage,
        onDismissError = actions.onDismissError,
        hasUnsavedChanges = editor.isDirty,
        actions = {
            PageCancelButton(text = stringResource(Res.string.close), onClick = actions.onClose)
            PageConfirmButton(stringResource(Res.string.save), onClick = actions.onSave, enabled = editor.isValid)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.catalog_pause_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            OptionalDate(
                stringResource(Res.string.catalog_pause_from),
                editor.from,
                today,
                isSaving = false,
                onChange = actions.onFromChange,
            )
            OptionalDate(
                stringResource(Res.string.catalog_pause_to),
                editor.to,
                today,
                isSaving = false,
                onChange = actions.onToChange,
            )
            if (!editor.isValid) {
                Text(stringResource(Res.string.catalog_pause_end_before_start), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun TalkPausePagePreview() = PreviewThemeWrapper {
    TalkPausePage(
        editor = TalkPauseEditor(12, from = LocalDate(2027, 3, 1), to = null),
        today = LocalDate(2027, 2, 7),
        actions = TalkPauseActions(),
    )
}

@ThemePreviews
@Composable
private fun TalkPausePageInvalidPreview() = PreviewThemeWrapper {
    TalkPausePage(
        editor = TalkPauseEditor(12, from = LocalDate(2027, 5, 31), to = LocalDate(2027, 3, 1)),
        today = LocalDate(2027, 2, 7),
        actions = TalkPauseActions(),
    )
}
