package de.geosphere.congregationplaner.talk.presentation.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_picker_note
import congregationplaner.shared.generated.resources.picker_no_member
import congregationplaner.shared.generated.resources.picker_search_name
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import org.jetbrains.compose.resources.stringResource

/** Selection from members of the congregation (speakers or chairmen) with search by name. */
@Composable
internal fun MemberPickerDialog(
    title: String,
    members: List<MemberRef>,
    onSelect: (MemberRef) -> Unit,
    onDismiss: () -> Unit,
    absentIds: Set<String> = emptySet(),
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(members, query) { members.matching(query) }
    SidePage(
        title = title,
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(Res.string.picker_search_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (matches.isEmpty()) item { Text(stringResource(Res.string.picker_no_member)) }
                items(matches, key = { it.memberId }) { member ->
                    MemberRow(member, absent = member.memberId in absentIds, onSelect = onSelect)
                }
            }
        }
    }
}

// An absent member stays in the list, so that the planner sees why they cannot be chosen.
@Composable
private fun MemberRow(member: MemberRef, absent: Boolean, onSelect: (MemberRef) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !absent) { onSelect(member) }
            .alpha(if (absent) ABSENT_ALPHA else 1f)
            .padding(vertical = 12.dp),
    ) {
        Text(member.displayName)
        if (absent) {
            Text(stringResource(Res.string.absence_picker_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private const val ABSENT_ALPHA = 0.5f

@ThemePreviews
@Composable
private fun MemberPickerDialogPreview() = PreviewThemeWrapper {
    MemberPickerDialog(
        title = "Redner wählen",
        members = listOf(MemberRef("1", "Muster", "Max"), MemberRef("2", "Beispiel", "Tim")),
        onSelect = {},
        onDismiss = {},
        absentIds = setOf("2"),
    )
}
