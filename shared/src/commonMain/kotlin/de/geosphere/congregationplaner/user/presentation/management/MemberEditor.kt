package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_appointment
import congregationplaner.shared.generated.resources.member_baptized
import congregationplaner.shared.generated.resources.member_data_of
import congregationplaner.shared.generated.resources.member_first_name
import congregationplaner.shared.generated.resources.member_gender
import congregationplaner.shared.generated.resources.member_last_name
import congregationplaner.shared.generated.resources.member_new_person
import congregationplaner.shared.generated.resources.member_speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.directory.TalkNumbersInput
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.presentation.contact.ContactFields
import de.geosphere.congregationplaner.user.presentation.contact.ProfileField
import de.geosphere.congregationplaner.user.presentation.labelRes
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MemberEditor(
    editor: MemberEditorState,
    isSaving: Boolean,
    onChange: (MemberProfile) -> Unit,
    onTalksChange: (String) -> Unit = {},
    family: EditorFamily = EditorFamily(),
    talks: List<Talk> = emptyList(),
    serviceGroups: List<ServiceGroup> = emptyList(),
) {
    val profile = editor.profile
    Card(colors = nightCardColors()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                editor.member?.let { stringResource(Res.string.member_data_of, it.label) }
                    ?: stringResource(Res.string.member_new_person),
                style = MaterialTheme.typography.titleMedium,
            )
            ProfileField(profile.firstName, stringResource(Res.string.member_first_name), !isSaving, {
                onChange(profile.copy(firstName = it))
            })
            ProfileField(profile.lastName, stringResource(Res.string.member_last_name), !isSaving, {
                onChange(profile.copy(lastName = it))
            })

            ChipGroup(stringResource(Res.string.member_gender)) {
                Gender.entries.forEach { gender ->
                    AppFilterChip(
                        selected = profile.gender == gender,
                        onClick = { onChange(profile.copy(gender = gender)) },
                        label = { Text(stringResource(gender.labelRes)) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.member_baptized), modifier = Modifier.weight(1f))
                AppSwitch(
                    checked = profile.baptized,
                    onCheckedChange = { onChange(profile.copy(baptized = it)) },
                )
            }
            if (profile.canHaveAppointment) {
                ChipGroup(stringResource(Res.string.member_appointment)) {
                    Appointment.entries.forEach { appointment ->
                        AppFilterChip(
                            selected = profile.appointment == appointment,
                            onClick = { onChange(profile.copy(appointment = appointment)) },
                            label = { Text(stringResource(appointment.labelRes)) },
                        )
                    }
                }
            }
            SpeakerFields(editor, talks, enabled = !isSaving, onChange = onChange, onTalksChange = onTalksChange)
            MemberFamilyFields(profile, family, enabled = !isSaving, onChange = onChange)
            MemberServiceGroupFields(profile, serviceGroups, enabled = !isSaving, onChange = onChange)

            ContactFields(profile, enabled = !isSaving, onChange = onChange)
        }
    }
}

/** The "speaker" switch and for speakers the numbers of their talks. */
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
        Text(stringResource(Res.string.member_speaker), modifier = Modifier.weight(1f))
        AppSwitch(
            checked = profile.isSpeaker,
            onCheckedChange = { onChange(profile.copy(isSpeaker = it)) },
            enabled = profile.canBeSpeaker,
        )
    }
    if (profile.isSpeaker) {
        TalkNumbersInput(editor.talksText, talks, onTalksChange, enabled)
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
        onChange = {},
        talks = listOf(Talk(12, "Der Weg zum Glück"), Talk(45, "Gottes Wort ist lebendig")),
    )
}
