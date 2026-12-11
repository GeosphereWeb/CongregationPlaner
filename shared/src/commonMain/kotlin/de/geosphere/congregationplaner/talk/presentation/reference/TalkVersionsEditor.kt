package de.geosphere.congregationplaner.talk.presentation.reference

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.usecase.TalkVersionEdit
import de.geosphere.congregationplaner.talk.presentation.schedule.TalkDateInput
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import kotlinx.datetime.LocalDate

/** Die Titelvarianten: je Variante Titel und Zeitraum; geplante Termine nehmen die Variante ihres Tages. */
@Composable
internal fun TalkVersions(
    editor: TalkEditorState,
    isSaving: Boolean,
    today: LocalDate,
    onEdit: (TalkVersionEdit) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Titel und Gültigkeit", style = MaterialTheme.typography.titleSmall)
        Text(
            "Ohne „Gültig ab“ gilt ein Titel von Anfang an, ohne „Gültig bis“ unbefristet. An Tagen ohne gültigen " +
                "Titel ist der Vortrag nicht verfügbar.",
            style = MaterialTheme.typography.bodySmall,
        )
        editor.problem?.let { Text(talkVersionProblemText(it), color = MaterialTheme.colorScheme.error) }
        editor.versions.forEachIndexed { index, version ->
            Card(colors = nightCardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = version.title,
                        onValueChange = { onEdit(TalkVersionEdit.Change(index, version.copy(title = it))) },
                        label = { Text("Titel") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSaving,
                    )
                    OptionalDate("Gültig ab", version.validFrom, today, isSaving) {
                        onEdit(TalkVersionEdit.Change(index, version.copy(validFrom = it)))
                    }
                    OptionalDate("Gültig bis", version.validTo, today, isSaving) {
                        onEdit(TalkVersionEdit.Change(index, version.copy(validTo = it)))
                    }
                    if (editor.canRemoveVersion) {
                        TextButton(onClick = { onEdit(TalkVersionEdit.Remove(index)) }, enabled = !isSaving) {
                            Text("Variante entfernen")
                        }
                    }
                }
            }
        }
        if (editor.canAddVersion) {
            TextButton(onClick = { onEdit(TalkVersionEdit.Add(today)) }, enabled = !isSaving) {
                Text("Titelvariante hinzufügen")
            }
        }
    }
}

/** Ein Datum, das auch offen bleiben darf: „setzen“ legt es auf heute, „Leeren“ macht es wieder offen. */
@Composable
internal fun OptionalDate(
    label: String,
    date: LocalDate?,
    today: LocalDate,
    isSaving: Boolean,
    onChange: (LocalDate?) -> Unit,
) {
    if (date == null) {
        TextButton(onClick = { onChange(today) }, enabled = !isSaving) { Text("$label setzen") }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TalkDateInput(date, label = label) { onChange(it) } }
            TextButton(onClick = { onChange(null) }, enabled = !isSaving) { Text("Leeren") }
        }
    }
}

@ThemePreviews
@Composable
private fun TalkVersionsPreview() = PreviewThemeWrapper {
    val talk = Talk(
        3,
        listOf(
            TalkVersion("Alter Titel", validTo = LocalDate(2026, 12, 31)),
            TalkVersion("Neuer Titel", validFrom = LocalDate(2027, 1, 1)),
        ),
    )
    TalkVersions(
        TalkEditorState("3", talk, canAddVersion = true, canRemoveVersion = true),
        isSaving = false,
        today = LocalDate(2026, 12, 10),
        onEdit = {},
    )
}
