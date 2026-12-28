package de.geosphere.congregationplaner.event.presentation

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.event_choose_icon
import congregationplaner.shared.generated.resources.event_no_icon
import congregationplaner.shared.generated.resources.event_search_icon
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Selection of an icon from the app set with search; [selected] is marked. */
@Composable
internal fun EventIconPickerDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    icons: List<String> = eventIconNames,
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(icons, query) { icons.matchingIcons(query) }
    SidePage(
        title = stringResource(Res.string.event_choose_icon),
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(Res.string.event_search_icon)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (matches.isEmpty()) Text(stringResource(Res.string.event_no_icon))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(56.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(matches, key = { it }) { name ->
                    IconCell(name, name == selected) { onSelect(name) }
                }
            }
        }
    }
}

@Composable
private fun IconCell(name: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier.size(56.dp)
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClickLabel = iconLabel(name), onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(eventTypeIcon(name)), contentDescription = iconLabel(name))
    }
}

@ThemePreviews
@Composable
private fun EventIconPickerDialogPreview() = PreviewThemeWrapper {
    EventIconPickerDialog(
        selected = "ic_cp_arena_duo",
        onSelect = {},
        onDismiss = {},
        icons = listOf("ic_cp_arena_duo", "ic_cp_wine_bread_duo", "ic_cp_persons_doorstep_duo", "ic_cp_square"),
    )
}
