package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_group
import congregationplaner.shared.generated.resources.member_no_duty
import congregationplaner.shared.generated.resources.member_no_group
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.presentation.labelRes
import org.jetbrains.compose.resources.stringResource

/** The section „Dienstgruppe“ of the member editor: the group and, for brothers in a group, the task. */
@Composable
internal fun MemberServiceGroupFields(
    profile: MemberProfile,
    groups: List<ServiceGroup>,
    enabled: Boolean,
    onChange: (MemberProfile) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.member_group), style = MaterialTheme.typography.labelLarge)
        OptionSelector(
            text = serviceGroupChoice(profile, groups).resolve(),
            noneText = stringResource(Res.string.member_no_group),
            options = groups.map { it.id to it.name },
            enabled = enabled,
        ) { onChange(profile.withServiceGroup(it)) }
        val roles = profile.allowedServiceGroupRoles
        if (roles.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<ServiceGroupRole?>(null) + roles).forEach { role ->
                    AppFilterChip(
                        selected = profile.serviceGroupRole == role,
                        onClick = { onChange(profile.copy(serviceGroupRole = role)) },
                        label = { Text(stringResource(role?.labelRes ?: Res.string.member_no_duty)) },
                        enabled = enabled,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun MemberServiceGroupFieldsPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val groups = listOf(ServiceGroup("g1", "Gruppe Nord"))
        val elder = MemberProfile(
            gender = Gender.MALE,
            baptized = true,
            appointment = Appointment.ELDER,
            serviceGroupId = "g1",
            serviceGroupRole = ServiceGroupRole.LEADER,
        )
        MemberServiceGroupFields(elder, groups, enabled = true, onChange = {})
        MemberServiceGroupFields(MemberProfile(serviceGroupId = "g1"), groups, enabled = true, onChange = {})
        MemberServiceGroupFields(MemberProfile(), emptyList(), enabled = false, onChange = {})
    }
}
