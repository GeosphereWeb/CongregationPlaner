package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole

/** The section „Dienstgruppe“ of the member editor: the group and, for brothers in a group, the task. */
@Composable
internal fun MemberServiceGroupFields(
    profile: MemberProfile,
    groups: List<ServiceGroup>,
    enabled: Boolean,
    onChange: (MemberProfile) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Dienstgruppe", style = MaterialTheme.typography.labelLarge)
        OptionSelector(
            text = serviceGroupChoice(profile, groups),
            noneText = "Keine Dienstgruppe",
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
                        label = { Text(role?.label ?: "Keine Aufgabe") },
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
