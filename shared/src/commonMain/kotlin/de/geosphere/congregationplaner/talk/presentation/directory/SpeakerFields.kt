package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.field.DropdownField
import de.geosphere.congregationplaner.ui.field.FormTextField
import de.geosphere.congregationplaner.ui.form.SwitchRow
import de.geosphere.congregationplaner.ui.rating.StarRating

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
    FormTextField("Familienname", speaker.lastName) { onChange(editor.copy(speaker = speaker.copy(lastName = it))) }
    FormTextField("Vorname", speaker.firstName) { onChange(editor.copy(speaker = speaker.copy(firstName = it))) }
    FormTextField("Handy", speaker.mobilePhone) { onChange(editor.copy(speaker = speaker.copy(mobilePhone = it))) }
    FormTextField("Festnetz", speaker.landlinePhone) {
        onChange(editor.copy(speaker = speaker.copy(landlinePhone = it)))
    }
    FormTextField("E-Mail", speaker.email) { onChange(editor.copy(speaker = speaker.copy(email = it))) }
    TalkNumbersInput(editor.talksText, talks, { onChange(editor.copy(talksText = it)) })
    StarRating(rankingStars(speaker.ranking)) {
        onChange(editor.copy(speaker = speaker.copy(ranking = nextRanking(speaker.ranking, it))))
    }
    SwitchRow(EXCLUDED_FROM_PLANNING_SWITCH, speaker.excludedFromPlanning) {
        onChange(editor.copy(speaker = speaker.copy(excludedFromPlanning = it)))
    }
    Text(
        "Ausgeschlossene Redner stehen bei „Redner wählen“ nicht mehr zur Auswahl; bestehende Termine bleiben.",
        style = MaterialTheme.typography.bodySmall,
    )
}

private const val EXCLUDED_FROM_PLANNING_SWITCH = "Von der Planung ausschließen"

/** Rating of the speaker in stars; a tap on the current star clears it. */

/** Selection of a speaker's congregation; the entries name the circuit because names can occur twice. */
@Composable
internal fun SpeakerCongregationPicker(directory: ExternalDirectory, selectedId: String, onSelect: (String) -> Unit) {
    DropdownField(
        label = "Versammlung",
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
internal fun TalkTitleLines(lines: List<String>) {
    Column {
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
