package de.geosphere.congregationplaner.talk.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.presentation.reference.OptionalDate
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.FormChanges
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate

/** Die Seite „Pause“: optional „inaktiv ab“ und „inaktiv bis“; ohne Datum bleibt der Vortrag dauerhaft inaktiv. */
@Composable
internal fun TalkPausePage(
    editor: TalkPauseEditor,
    today: LocalDate,
    actions: TalkPauseActions,
    errorMessage: String? = null,
) {
    SidePage(
        title = editor.title,
        onDismiss = actions.onClose,
        errorMessage = errorMessage,
        onDismissError = actions.onDismissError,
        changes = FormChanges(editor.isDirty, editor.isValid, actions.onSave),
        actions = {
            PageCancelButton(text = "Schließen", onClick = actions.onClose)
            PageConfirmButton("Speichern", onClick = actions.onSave, enabled = editor.isValid)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Ohne Datum bleibt der Vortrag dauerhaft abgeschaltet. Mit „ab“ und „bis“ " +
                    "gilt die Pause nur in diesem Zeitraum und endet von selbst.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OptionalDate("inaktiv ab", editor.from, today, isSaving = false, onChange = actions.onFromChange)
            OptionalDate("inaktiv bis", editor.to, today, isSaving = false, onChange = actions.onToChange)
            if (!editor.isValid) {
                Text("Das Ende liegt vor dem Beginn.", color = MaterialTheme.colorScheme.error)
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
