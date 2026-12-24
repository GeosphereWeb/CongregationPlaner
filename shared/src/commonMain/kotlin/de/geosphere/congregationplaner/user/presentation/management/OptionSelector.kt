package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews

/** A button with the current choice [text] that opens a menu of [noneText] (`null`) and the [options] (id to name). */
@Composable
internal fun OptionSelector(
    text: String,
    noneText: String,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) { Text("$text ▾") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf(null to noneText) + options).forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun OptionSelectorPreview() = PreviewThemeWrapper {
    OptionSelector("Dienstgruppe: Gruppe Nord", "Keine Dienstgruppe", emptyList(), enabled = true, onSelect = {})
}
