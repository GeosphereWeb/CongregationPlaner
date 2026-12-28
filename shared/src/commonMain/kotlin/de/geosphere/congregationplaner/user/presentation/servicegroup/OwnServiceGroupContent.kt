package de.geosphere.congregationplaner.user.presentation.servicegroup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_family_of
import congregationplaner.shared.generated.resources.member_group_not_found
import congregationplaner.shared.generated.resources.member_hide_contact
import congregationplaner.shared.generated.resources.member_own_group_failed
import congregationplaner.shared.generated.resources.member_show_contact
import de.geosphere.congregationplaner.HostPlatform
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.presentation.text.resolveJoined
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactButton
import de.geosphere.congregationplaner.talk.presentation.common.contactMenuEntries
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.ui.pane.ListPaneHeader
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Family
import de.geosphere.congregationplaner.user.domain.model.FamilyOverview
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.presentation.management.MemberCard
import de.geosphere.congregationplaner.user.presentation.management.memberTitle
import org.jetbrains.compose.resources.stringResource

/** The members of the own service group by family, read only; a tap on a person shows the contact data. */
@Composable
internal fun OwnServiceGroupContent(
    state: OwnServiceGroupUiState,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.name?.let { ListPaneHeader(it) }
        state.errorMessage?.let { ErrorBanner(it.resolve(), onDismissError) }
        when {
            !state.canView -> NoPermissionState()
            state.isLoading -> LoadingState()
            state.name != null -> MemberList(state.members, state.currentUserId)
            state.errorMessage == null -> EmptyState(stringResource(Res.string.member_group_not_found))
        }
    }
}

@Composable
private fun MemberList(members: FamilyOverview, currentUserId: String?) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(members.families, key = { "family-${it.head.uid}" }) { family ->
            MemberCard {
                Text(
                    stringResource(Res.string.member_family_of, family.name),
                    style = MaterialTheme.typography.titleSmall,
                    color = NightColors.Lavender,
                    modifier = Modifier.padding(12.dp).semantics { heading() },
                )
                ContactRow(family.head, isHead = true, currentUserId)
                family.relatives.forEach { ContactRow(it, isHead = false, currentUserId) }
            }
        }
        items(members.singles, key = { it.uid }) { member ->
            MemberCard { ContactRow(member, isHead = null, currentUserId) }
        }
    }
}

@Composable
private fun ContactRow(member: AppUser, isHead: Boolean?, currentUserId: String?, initiallyExpanded: Boolean = false) {
    var expanded by rememberSaveable(member.uid) { mutableStateOf(initiallyExpanded) }
    if (isHead != null) HorizontalDivider(color = NightColors.Border)
    val toggleLabel = if (expanded) {
        stringResource(Res.string.member_hide_contact)
    } else {
        stringResource(Res.string.member_show_contact)
    }
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = toggleLabel,
            ) { expanded = !expanded }
            .padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(memberTitle(member, member.uid == currentUserId).resolve(), color = NightColors.OnBackground)
            memberPlace(member, isHead).takeIf { it.isNotEmpty() }?.let {
                Text(
                    it.resolveJoined(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = NightColors.OnBackgroundMuted,
                )
            }
            if (expanded) {
                memberDetails(member).forEach {
                    Text(
                        it.resolve(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NightColors.OnBackgroundBody,
                    )
                }
            }
        }
        val entries = contactMenuEntries(memberContact(member), includeCalls = !HostPlatform.isDesktop)
        if (entries.isNotEmpty()) SpeakerContactButton(entries)
    }
}

internal val previewOwnServiceGroup = OwnServiceGroupUiState(
    canView = true,
    currentUserId = "2",
    name = "Gruppe Nord",
    members = FamilyOverview(
        families = listOf(
            Family(
                head = AppUser(
                    uid = "1",
                    profile = MemberProfile(
                        lastName = "Muster",
                        firstName = "Max",
                        mobilePhone = "+49 170 1234567",
                        serviceGroupRole = ServiceGroupRole.LEADER,
                    ),
                ),
                relatives = listOf(
                    AppUser(
                        uid = "3",
                        profile = MemberProfile(
                            lastName = "Muster",
                            firstName = "Anna",
                            relationToHead = FamilyRelation.SPOUSE,
                        ),
                    ),
                ),
            ),
        ),
        singles = listOf(
            AppUser(
                uid = "2",
                profile = MemberProfile(
                    lastName = "Berg",
                    firstName = "Tim",
                    serviceGroupRole = ServiceGroupRole.ASSISTANT,
                ),
            ),
        ),
    ),
    isLoading = false,
)

@ThemePreviews
@Composable
private fun OwnServiceGroupPreview() = PreviewThemeWrapper {
    OwnServiceGroupContent(previewOwnServiceGroup, onDismissError = {})
}

@ThemePreviews
@Composable
private fun ContactRowExpandedPreview() = PreviewThemeWrapper {
    val family = previewOwnServiceGroup.members.families.first()
    MemberCard {
        ContactRow(family.head, isHead = true, currentUserId = null, initiallyExpanded = true)
        ContactRow(family.relatives.first(), isHead = false, currentUserId = null, initiallyExpanded = true)
    }
}

@ThemePreviews
@Composable
private fun OwnServiceGroupMissingPreview() = PreviewThemeWrapper {
    OwnServiceGroupContent(OwnServiceGroupUiState(canView = true, isLoading = false), onDismissError = {})
}

@ThemePreviews
@Composable
private fun OwnServiceGroupErrorPreview() = PreviewThemeWrapper {
    OwnServiceGroupContent(
        OwnServiceGroupUiState(
            canView = true,
            isLoading = false,
            errorMessage = UiText(Res.string.member_own_group_failed),
        ),
        onDismissError = {},
    )
}
