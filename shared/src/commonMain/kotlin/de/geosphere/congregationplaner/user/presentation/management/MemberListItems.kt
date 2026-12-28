package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_without_family
import congregationplaner.shared.generated.resources.member_without_group
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.presentation.text.resolveJoined
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.nav.NavCardRow
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import org.jetbrains.compose.resources.stringResource

/** The members of [state] in the chosen list view; [onEdit] is called only for members that can be opened now. */
internal fun LazyListScope.memberItems(
    state: UserManagementUiState,
    onEditGroup: (ServiceGroup) -> Unit = {},
    onEdit: (AppUser) -> Unit,
) {
    val open: (AppUser) -> Unit = { if (state.canOpen(it)) onEdit(it) }
    val selectedUid = state.editor?.member?.uid
    when (state.listView) {
        MemberListView.PERSONS -> memberRows(state.members, state, open)
        MemberListView.FAMILIES -> {
            val list = state.familyList
            memberRows(list.waiting, state, open)
            items(list.families, key = { "family-${it.head.uid}" }) { family ->
                FamilyCard(family, state.currentUserId, selectedUid, open)
            }
            if (list.withoutFamily.isNotEmpty()) {
                item(key = "no-family") {
                    ListHeading(stringResource(Res.string.member_without_family))
                }
            }
            memberRows(list.withoutFamily, state, open)
        }
        MemberListView.SERVICE_GROUPS -> {
            val list = state.groupList
            memberRows(list.waiting, state, open)
            items(list.groups, key = { "group-${it.group.id}" }) { group ->
                ServiceGroupCard(group, state.currentUserId, selectedUid, onEditGroup, open)
            }
            if (list.withoutGroup.isNotEmpty()) {
                item(key = "no-group") {
                    ListHeading(stringResource(Res.string.member_without_group))
                }
            }
            memberRows(list.withoutGroup, state, open)
        }
    }
}

private fun LazyListScope.memberRows(members: List<AppUser>, state: UserManagementUiState, onOpen: (AppUser) -> Unit) =
    items(members, key = { it.uid }) { member ->
        NavCardRow(
            title = memberTitle(member, member.uid == state.currentUserId).resolve(),
            onClick = { onOpen(member) },
            supportingText = memberSubtitle(member, state.groupOf(member)).resolveJoined(" · "),
            selected = state.editor?.member?.uid == member.uid,
            badge = memberBadge(member)?.resolve(),
        )
    }

@Composable
private fun ListHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = NightColors.Lavender,
        modifier = Modifier.semantics { heading() },
    )
}

/** Switches between the list views. */
@Composable
internal fun ListViewChips(selected: MemberListView, onSelect: (MemberListView) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MemberListView.entries.forEach { view ->
            AppFilterChip(selected = view == selected, onClick = {
                onSelect(view)
            }, label = { Text(stringResource(view.label)) })
        }
    }
}

@ThemePreviews
@Composable
private fun ListViewChipsPreview() = PreviewThemeWrapper {
    ListViewChips(MemberListView.FAMILIES, onSelect = {})
}
