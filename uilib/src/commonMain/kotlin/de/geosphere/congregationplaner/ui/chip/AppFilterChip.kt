package de.geosphere.congregationplaner.ui.chip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews

/**
 * Filter chip that also closes the on-screen keyboard when tapped: it clears the focus of a text field, but only in
 * touch mode, so that keyboard users stay on the chip.
 */
@Composable
@Suppress("LongParameterList")
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled, selected),
) {
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    FilterChip(
        selected = selected,
        onClick = {
            if (inputModeManager.inputMode == InputMode.Touch) focusManager.clearFocus()
            onClick()
        },
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        colors = colors,
        border = border,
    )
}

@ThemePreviews
@Composable
private fun AppFilterChipPreview() = PreviewThemeWrapper {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFilterChip(selected = true, onClick = {}, label = { Text("Brüder") })
        AppFilterChip(selected = false, onClick = {}, label = { Text("Älteste") })
        AppFilterChip(selected = true, onClick = {}, label = { Text("Alle") }, enabled = false)
    }
}
