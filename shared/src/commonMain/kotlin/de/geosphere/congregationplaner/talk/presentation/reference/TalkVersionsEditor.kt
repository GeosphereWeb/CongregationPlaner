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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_add_version
import congregationplaner.shared.generated.resources.catalog_clear_date
import congregationplaner.shared.generated.resources.catalog_remove_version
import congregationplaner.shared.generated.resources.catalog_set_date
import congregationplaner.shared.generated.resources.catalog_title_field
import congregationplaner.shared.generated.resources.catalog_valid_from
import congregationplaner.shared.generated.resources.catalog_valid_to
import congregationplaner.shared.generated.resources.catalog_versions_heading
import congregationplaner.shared.generated.resources.catalog_versions_hint
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.usecase.TalkVersionEdit
import de.geosphere.congregationplaner.talk.presentation.schedule.TalkDateInput
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The title versions: per version title and period; scheduled slots take the version of their day. */
@Composable
internal fun TalkVersions(
    editor: TalkEditorState,
    isSaving: Boolean,
    today: LocalDate,
    onEdit: (TalkVersionEdit) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.catalog_versions_heading), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(Res.string.catalog_versions_hint),
            style = MaterialTheme.typography.bodySmall,
        )
        editor.problem?.let { Text(talkVersionProblemText(it).resolve(), color = MaterialTheme.colorScheme.error) }
        editor.versions.forEachIndexed { index, version ->
            Card(colors = nightCardColors()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = version.title,
                        onValueChange = { onEdit(TalkVersionEdit.Change(index, version.copy(title = it))) },
                        label = { Text(stringResource(Res.string.catalog_title_field)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSaving,
                    )
                    OptionalDate(stringResource(Res.string.catalog_valid_from), version.validFrom, today, isSaving) {
                        onEdit(TalkVersionEdit.Change(index, version.copy(validFrom = it)))
                    }
                    OptionalDate(stringResource(Res.string.catalog_valid_to), version.validTo, today, isSaving) {
                        onEdit(TalkVersionEdit.Change(index, version.copy(validTo = it)))
                    }
                    if (editor.canRemoveVersion) {
                        TextButton(onClick = { onEdit(TalkVersionEdit.Remove(index)) }, enabled = !isSaving) {
                            Text(stringResource(Res.string.catalog_remove_version))
                        }
                    }
                }
            }
        }
        if (editor.canAddVersion) {
            TextButton(onClick = { onEdit(TalkVersionEdit.Add(today)) }, enabled = !isSaving) {
                Text(stringResource(Res.string.catalog_add_version))
            }
        }
    }
}

/** A date that may also stay open: "set" puts it on today, "clear" makes it open again. */
@Composable
internal fun OptionalDate(
    label: String,
    date: LocalDate?,
    today: LocalDate,
    isSaving: Boolean,
    onChange: (LocalDate?) -> Unit,
) {
    if (date == null) {
        TextButton(onClick = {
            onChange(today)
        }, enabled = !isSaving) { Text(stringResource(Res.string.catalog_set_date, label)) }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TalkDateInput(date, label = label) { onChange(it) } }
            TextButton(onClick = {
                onChange(null)
            }, enabled = !isSaving) { Text(stringResource(Res.string.catalog_clear_date)) }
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
