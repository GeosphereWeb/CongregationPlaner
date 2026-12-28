package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_edit_group
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupMembers
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.presentation.labelRes
import org.jetbrains.compose.resources.stringResource

/** One service group in the member list: the name opens the group, every person can be opened. */
@Composable
internal fun ServiceGroupCard(
    group: ServiceGroupMembers,
    currentUserId: String?,
    selectedUid: String?,
    onEditGroup: (ServiceGroup) -> Unit,
    onSelect: (AppUser) -> Unit,
) {
    val editLabel = stringResource(Res.string.member_edit_group)
    MemberCard {
        Text(
            serviceGroupTitle(group),
            style = MaterialTheme.typography.titleSmall,
            color = NightColors.Lavender,
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = editLabel) { onEditGroup(group.group) }
                .padding(12.dp)
                .semantics { heading() },
        )
        group.members.forEach {
            val duty = it.profile.serviceGroupRole?.let { role -> stringResource(role.labelRes) }
            MemberCardRow(it, duty, currentUserId, selectedUid, onSelect)
        }
    }
}

@ThemePreviews
@Composable
private fun ServiceGroupCardPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val leader = MemberProfile(lastName = "Muster", firstName = "Max", serviceGroupRole = ServiceGroupRole.LEADER)
        val group = ServiceGroupMembers(
            ServiceGroup("g1", "Gruppe Nord"),
            listOf(
                AppUser(uid = "1", approved = true, profile = leader),
                AppUser(uid = "2", approved = true, profile = MemberProfile(lastName = "Berg", firstName = "Lea")),
            ),
        )
        ServiceGroupCard(group, currentUserId = "1", selectedUid = "2", onEditGroup = {}, onSelect = {})
        ServiceGroupCard(
            ServiceGroupMembers(ServiceGroup("g2", "Gruppe Süd"), emptyList()),
            currentUserId = null,
            selectedUid = null,
            onEditGroup = {},
            onSelect = {},
        )
    }
}
