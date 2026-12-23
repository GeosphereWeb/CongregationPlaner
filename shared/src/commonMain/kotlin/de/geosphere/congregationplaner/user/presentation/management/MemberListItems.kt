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
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.nav.NavCardRow
import de.geosphere.congregationplaner.user.domain.model.AppUser

/** The members of [state] in the chosen list view; [onEdit] is called only for members that can be opened now. */
internal fun LazyListScope.memberItems(state: UserManagementUiState, onEdit: (AppUser) -> Unit) {
    val open: (AppUser) -> Unit = { if (state.canOpen(it)) onEdit(it) }
    val selectedUid = state.editor?.member?.uid
    when (state.listView) {
        MemberListView.PERSONS -> memberRows(state.members, state.currentUserId, selectedUid, open)
        MemberListView.FAMILIES -> {
            val list = state.familyList
            memberRows(list.waiting, state.currentUserId, selectedUid, open)
            items(list.families, key = { "family-${it.head.uid}" }) { family ->
                FamilyCard(family, state.currentUserId, selectedUid, open)
            }
            if (list.withoutFamily.isNotEmpty()) item(key = "no-family") { ListHeading("Ohne Familie") }
            memberRows(list.withoutFamily, state.currentUserId, selectedUid, open)
        }
    }
}

private fun LazyListScope.memberRows(
    members: List<AppUser>,
    currentUserId: String?,
    selectedUid: String?,
    onOpen: (AppUser) -> Unit,
) = items(members, key = { it.uid }) { member ->
    NavCardRow(
        title = memberTitle(member, member.uid == currentUserId),
        onClick = { onOpen(member) },
        supportingText = memberSubtitle(member),
        selected = selectedUid == member.uid,
        badge = memberBadge(member),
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
            AppFilterChip(selected = view == selected, onClick = { onSelect(view) }, label = { Text(view.label) })
        }
    }
}

@ThemePreviews
@Composable
private fun ListViewChipsPreview() = PreviewThemeWrapper {
    ListViewChips(MemberListView.FAMILIES, onSelect = {})
}
