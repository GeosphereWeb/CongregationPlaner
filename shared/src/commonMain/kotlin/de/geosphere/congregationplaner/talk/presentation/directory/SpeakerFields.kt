package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_kind_email
import congregationplaner.shared.generated.resources.directory_congregation
import congregationplaner.shared.generated.resources.directory_exclude
import congregationplaner.shared.generated.resources.directory_excluded_hint
import congregationplaner.shared.generated.resources.directory_landline
import congregationplaner.shared.generated.resources.directory_last_name
import congregationplaner.shared.generated.resources.directory_mobile
import congregationplaner.shared.generated.resources.first_name
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.field.DropdownField
import de.geosphere.congregationplaner.ui.field.FormTextField
import de.geosphere.congregationplaner.ui.form.SwitchRow
import de.geosphere.congregationplaner.ui.rating.StarRating
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SpeakerFields(
    editor: ExternalDirectoryEditor.Speaker,
    directory: ExternalDirectory,
    talks: List<Talk>,
    onChange: (ExternalDirectoryEditor.Speaker) -> Unit,
) {
    val speaker = editor.speaker
    SpeakerCongregationPicker(directory, speaker.congregationId) {
        onChange(editor.copy(speaker = speaker.copy(congregationId = it)))
    }
    FormTextField(stringResource(Res.string.directory_last_name), speaker.lastName) {
        onChange(editor.copy(speaker = speaker.copy(lastName = it)))
    }
    FormTextField(stringResource(Res.string.first_name), speaker.firstName) {
        onChange(editor.copy(speaker = speaker.copy(firstName = it)))
    }
    FormTextField(stringResource(Res.string.directory_mobile), speaker.mobilePhone) {
        onChange(editor.copy(speaker = speaker.copy(mobilePhone = it)))
    }
    FormTextField(stringResource(Res.string.directory_landline), speaker.landlinePhone) {
        onChange(editor.copy(speaker = speaker.copy(landlinePhone = it)))
    }
    FormTextField(stringResource(Res.string.contact_kind_email), speaker.email) {
        onChange(editor.copy(speaker = speaker.copy(email = it)))
    }
    TalkNumbersInput(editor.talksText, talks, { onChange(editor.copy(talksText = it)) })
    StarRating(rankingStars(speaker.ranking)) {
        onChange(editor.copy(speaker = speaker.copy(ranking = nextRanking(speaker.ranking, it))))
    }
    SwitchRow(stringResource(Res.string.directory_exclude), speaker.excludedFromPlanning) {
        onChange(editor.copy(speaker = speaker.copy(excludedFromPlanning = it)))
    }
    Text(
        stringResource(Res.string.directory_excluded_hint),
        style = MaterialTheme.typography.bodySmall,
    )
}

/** Selection of a speaker's congregation; the entries name the circuit because names can occur twice. */
@Composable
internal fun SpeakerCongregationPicker(directory: ExternalDirectory, selectedId: String, onSelect: (String) -> Unit) {
    DropdownField(
        label = stringResource(Res.string.directory_congregation),
        value = directory.congregationLabel(selectedId),
        options = directory.congregations,
        optionText = { directory.congregationLabel(it) },
        onSelect = { onSelect(it.id) },
    )
}

@ThemePreviews
@Composable
private fun SpeakerFieldsPreview() = PreviewThemeWrapper {
    Column {
        val previewTalks = listOf(Talk(12, "Der Weg zum Glück"), Talk(45, "Gottes Wort ist lebendig"))
        // 999 is not in the talk list and is marked as such.
        val editor = ExternalDirectoryEditor.Speaker(previewSpeaker, "12, 45, 999", previewSpeaker)
        SpeakerFields(editor, previewDirectory, previewTalks) {}
        val excluded = previewSpeaker.copy(excludedFromPlanning = true)
        SpeakerFields(ExternalDirectoryEditor.Speaker(excluded, "12, 45", excluded), previewDirectory, emptyList()) {}
    }
}

/** The titles for the entered talk numbers, one line "number – title" each (also in the member editor). */
@Composable
internal fun TalkTitleLines(lines: List<UiText>) {
    Column {
        lines.forEach { Text(it.resolve(), style = MaterialTheme.typography.bodySmall) }
    }
}
