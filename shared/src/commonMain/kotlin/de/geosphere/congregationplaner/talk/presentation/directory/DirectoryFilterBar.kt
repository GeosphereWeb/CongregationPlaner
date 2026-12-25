package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.presentation.picker.label
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.field.AppSwitch

/**
 * Speaker search as in "choose speaker" (family name, first name or congregation) and filter by circuits and
 * congregations (several of each); every input applies immediately. Without a circuit all congregations can be chosen;
 * the search in the menu narrows them from the second letter.
 */
@Composable
internal fun DirectoryFilterBar(state: ExternalDirectoryUiState, actions: ExternalDirectoryActions) {
    val directory = state.directory
    if (directory.circuits.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.speakerQuery,
            onValueChange = actions.onSearchSpeakers,
            label = { Text("Name suchen") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        CircuitAndCongregationFilter(
            directory = directory,
            filter = state.filter,
            congregationQuery = state.congregationQuery,
            actions = DirectoryFilterActions(
                onToggleCircuit = actions.onToggleCircuit,
                onClearCircuits = actions.onClearCircuits,
                onToggleCongregation = actions.onToggleCongregation,
                onClearCongregations = actions.onClearCongregations,
                onSearchCongregations = actions.onSearchCongregations,
            ),
        )
        if (state.canSortByLastVisit) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSwitch(checked = state.sortByLastVisit, onCheckedChange = actions.onSortByLastVisit)
                Text("Nach letztem Besuch")
            }
        }
    }
}

/** Callbacks of [CircuitAndCongregationFilter]. */
internal class DirectoryFilterActions(
    val onToggleCircuit: (String) -> Unit,
    val onClearCircuits: () -> Unit,
    val onToggleCongregation: (String) -> Unit,
    val onClearCongregations: () -> Unit,
    val onSearchCongregations: (String) -> Unit,
)

/** The "Kreis" and "Versammlung" menus (several choices each), used in the speaker list and in the speaker picker. */
@Composable
internal fun CircuitAndCongregationFilter(
    directory: ExternalDirectory,
    filter: DirectoryFilter,
    congregationQuery: String,
    actions: DirectoryFilterActions,
) {
    val circuits = directory.circuitOptions(filter)
    val congregations = directory.congregationOptions(filter, congregationQuery)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FilterMenu(
            title = "Kreis",
            summary = directory.circuitFilterSummary(filter),
            options = circuits,
            actions = FilterMenuActions(actions.onToggleCircuit, actions.onClearCircuits, "Alle Kreise"),
            modifier = Modifier.weight(1f),
        )
        FilterMenu(
            title = "Versammlung",
            summary = directory.congregationFilterSummary(filter),
            options = congregations,
            actions = FilterMenuActions(
                actions.onToggleCongregation,
                actions.onClearCongregations,
                "Alle Versammlungen",
            ),
            query = congregationQuery,
            onQueryChange = actions.onSearchCongregations,
            modifier = Modifier.weight(1f),
        )
    }
}

internal class FilterMenuActions(val onToggle: (String) -> Unit, val onClear: () -> Unit, val clearLabel: String)

/** Selection field with a check mark per entry; the menu stays open so that several can be chosen. */
@Composable
internal fun FilterMenu(
    title: String,
    summary: String,
    options: List<FilterOption>,
    actions: FilterMenuActions,
    modifier: Modifier = Modifier,
    query: String? = null,
    onQueryChange: (String) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.labelMedium)
        OutlinedButton(onClick = {
            expanded = true
        }, modifier = Modifier.fillMaxWidth()) { Text(summary, maxLines = 1) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (query != null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Name suchen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                )
            }
            DropdownMenuItem(text = { Text(actions.clearLabel) }, onClick = actions.onClear)
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    leadingIcon = { Checkbox(checked = option.selected, onCheckedChange = null) },
                    onClick = { actions.onToggle(option.id) },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun DirectoryFilterBarPreview() = PreviewThemeWrapper {
    Column {
        DirectoryFilterBar(previewDirectoryState, ExternalDirectoryActions())
        DirectoryFilterBar(
            previewDirectoryState.copy(
                filter = DirectoryFilter(circuitIds = setOf("c1"), congregationIds = setOf("g1")),
                speakerQuery = "Bei",
            ),
            ExternalDirectoryActions(),
        )
    }
}
