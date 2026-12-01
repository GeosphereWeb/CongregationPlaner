package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.common.rememberToday
import de.geosphere.congregationplaner.talk.presentation.directory.TalkTitleLines
import de.geosphere.congregationplaner.talk.presentation.directory.talkTitleLines
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.presentation.contact.ContactFields
import de.geosphere.congregationplaner.user.presentation.contact.ProfileField

@Composable
internal fun MemberEditor(
    editor: MemberEditorState,
    isSaving: Boolean,
    isDirty: Boolean,
    onChange: (MemberProfile) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onTalksChange: (String) -> Unit = {},
    family: EditorFamily = EditorFamily(),
    talks: List<Talk> = emptyList(),
) {
    val profile = editor.profile
    Card(colors = nightCardColors()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                editor.member?.let { "Angaben von ${it.label}" } ?: "Neue Person ohne Konto",
                style = MaterialTheme.typography.titleMedium,
            )
            ProfileField(profile.firstName, "Vorname", !isSaving, {
                onChange(profile.copy(firstName = it))
            })
            ProfileField(profile.lastName, "Familienname", !isSaving, {
                onChange(profile.copy(lastName = it))
            })

            ChipGroup("Geschlecht") {
                Gender.entries.forEach { gender ->
                    FilterChip(
                        selected = profile.gender == gender,
                        onClick = { onChange(profile.copy(gender = gender)) },
                        label = { Text(gender.label) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Getauft", modifier = Modifier.weight(1f))
                AppSwitch(
                    checked = profile.baptized,
                    onCheckedChange = { onChange(profile.copy(baptized = it)) },
                )
            }
            if (profile.canHaveAppointment) {
                ChipGroup("Dienstamt") {
                    Appointment.entries.forEach { appointment ->
                        FilterChip(
                            selected = profile.appointment == appointment,
                            onClick = { onChange(profile.copy(appointment = appointment)) },
                            label = { Text(appointment.label) },
                        )
                    }
                }
            }
            SpeakerFields(editor, talks, enabled = !isSaving, onChange = onChange, onTalksChange = onTalksChange)
            MemberFamilyFields(profile, family, enabled = !isSaving, onChange = onChange)

            ContactFields(profile, enabled = !isSaving, onChange = onChange)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, enabled = !isSaving && isDirty) {
                    Text(if (isSaving) "Speichert …" else "Speichern")
                }
                TextButton(onClick = onCancel, enabled = !isSaving) {
                    Text("Abbrechen")
                }
            }
        }
    }
}

/** Der Schalter „Redner“ und für Redner die Nummern ihrer Vorträge. */
@Composable
private fun SpeakerFields(
    editor: MemberEditorState,
    talks: List<Talk>,
    enabled: Boolean,
    onChange: (MemberProfile) -> Unit,
    onTalksChange: (String) -> Unit,
) {
    val profile = editor.profile
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Redner", modifier = Modifier.weight(1f))
        AppSwitch(
            checked = profile.isSpeaker,
            onCheckedChange = { onChange(profile.copy(isSpeaker = it)) },
            enabled = profile.canBeSpeaker,
        )
    }
    if (profile.isSpeaker) {
        ProfileField(editor.talksText, "Vorträge (Nummern, z. B. 12, 45)", enabled, onTalksChange)
        TalkTitleLines(talkTitleLines(editor.talksText, talks, rememberToday()))
    }
}

@Composable
private fun ChipGroup(label: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

@ThemePreviews
@Composable
private fun MemberEditorPreview() = PreviewThemeWrapper {
    MemberEditor(
        editor = MemberEditorState(
            profile = MemberProfile(
                lastName = "Muster",
                firstName = "Max",
                gender = Gender.MALE,
                baptized = true,
                appointment = Appointment.ELDER,
                mobilePhone = "+49 170 1234567",
                isSpeaker = true,
                talkNumbers = listOf(12, 45),
            ),
            member = AppUser(uid = "1", email = "max@example.com"),
        ),
        isSaving = false,
        isDirty = true,
        onChange = {},
        onSave = {},
        onCancel = {},
        talks = listOf(Talk(12, "Der Weg zum Glück"), Talk(45, "Gottes Wort ist lebendig")),
    )
}
