package de.geosphere.congregationplaner.user.presentation.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.appearance_title
import congregationplaner.shared.generated.resources.theme_mode_dark
import congregationplaner.shared.generated.resources.theme_mode_light
import congregationplaner.shared.generated.resources.theme_mode_system
import congregationplaner.shared.generated.resources.theme_style_blue
import congregationplaner.shared.generated.resources.theme_style_night
import congregationplaner.shared.generated.resources.theme_style_purple
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemeMode
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.ThemeStyle
import de.geosphere.congregationplaner.user.di.ThemeGraph
import de.geosphere.congregationplaner.user.domain.repository.ThemePreference
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** "Darstellung" in the settings; the choice applies immediately and is stored on the device. */
@Composable
fun ThemeSection(modifier: Modifier = Modifier) {
    val viewModel = rememberScopedViewModel { createGraph<ThemeGraph>().themeViewModel }
    val preference by viewModel.preference.collectAsState()
    ThemeSettings(preference, viewModel::selectStyle, viewModel::selectMode, modifier)
}

@Composable
private fun ThemeSettings(
    preference: ThemePreference,
    onSelectStyle: (ThemeStyle) -> Unit,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.appearance_title), style = MaterialTheme.typography.titleSmall)
        Choice(ThemeStyle.entries, preference.style, { stringResource(it.label) }, onSelectStyle)
        // The night-blue design is always dark.
        val modeSelectable = preference.style != ThemeStyle.NIGHT
        Choice(ThemeMode.entries, preference.mode, { stringResource(it.label) }, onSelectMode, modeSelectable)
    }
}

@Composable
private fun <T> Choice(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
) {
    SingleChoiceSegmentedButtonRow {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                enabled = enabled,
                label = { Text(label(option)) },
            )
        }
    }
}

private val ThemeStyle.label: StringResource
    get() = when (this) {
        ThemeStyle.NIGHT -> Res.string.theme_style_night
        ThemeStyle.BLUE -> Res.string.theme_style_blue
        ThemeStyle.PURPLE -> Res.string.theme_style_purple
    }

private val ThemeMode.label: StringResource
    get() = when (this) {
        ThemeMode.SYSTEM -> Res.string.theme_mode_system
        ThemeMode.LIGHT -> Res.string.theme_mode_light
        ThemeMode.DARK -> Res.string.theme_mode_dark
    }

@ThemePreviews
@Composable
private fun ThemeSettingsNightPreview() = PreviewThemeWrapper {
    ThemeSettings(ThemePreference(), {}, {})
}

@ThemePreviews
@Composable
private fun ThemeSettingsBlueDarkPreview() = PreviewThemeWrapper {
    ThemeSettings(ThemePreference(ThemeStyle.BLUE, ThemeMode.DARK), {}, {})
}
