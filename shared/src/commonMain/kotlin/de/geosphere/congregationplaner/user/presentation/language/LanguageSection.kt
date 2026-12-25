package de.geosphere.congregationplaner.user.presentation.language

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.language_system
import congregationplaner.shared.generated.resources.language_title
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.user.di.LanguageGraph
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.stringResource

/** "Sprache" in the settings; the choice applies immediately and is stored on the device. */
@Composable
fun LanguageSection(modifier: Modifier = Modifier) {
    val viewModel = rememberScopedViewModel { createGraph<LanguageGraph>().languageViewModel }
    val language by viewModel.language.collectAsState()
    LanguageSettings(language, viewModel::select, modifier)
}

@Composable
private fun LanguageSettings(selected: AppLanguage, onSelect: (AppLanguage) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.language_title), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { language ->
                AppFilterChip(
                    selected = language == selected,
                    onClick = { onSelect(language) },
                    label = { Text(languageName(language)) },
                )
            }
        }
    }
}

// Each language is named in itself, so that it can be found whatever is currently selected.
@Composable
private fun languageName(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(Res.string.language_system)
    AppLanguage.GERMAN -> "Deutsch"
    AppLanguage.ENGLISH -> "English"
    AppLanguage.DUTCH -> "Nederlands"
}

@ThemePreviews
@Composable
private fun LanguageSettingsPreview() = PreviewThemeWrapper {
    LanguageSettings(AppLanguage.SYSTEM, {})
}
