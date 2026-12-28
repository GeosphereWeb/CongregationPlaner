package de.geosphere.congregationplaner.organization.presentation.country

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_country
import congregationplaner.shared.generated.resources.catalog_retry
import congregationplaner.shared.generated.resources.catalog_select_country
import congregationplaner.shared.generated.resources.countries_load_failed
import de.geosphere.congregationplaner.organization.domain.model.CountryOption
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.field.DropdownField
import org.jetbrains.compose.resources.stringResource

/** Selection of an existing country; shows loading and load errors with "retry". */
@Composable
internal fun CountryPicker(
    state: CountryChoiceState,
    onSelect: (CountryRef) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DropdownField(
                label = stringResource(Res.string.catalog_country),
                value = state.selectedOption?.displayName ?: stringResource(Res.string.catalog_select_country),
                options = state.countries,
                optionText = { it.displayName },
                onSelect = { onSelect(it.ref) },
                modifier = Modifier.weight(1f),
                enabled = enabled && state.countries.isNotEmpty(),
            )
            if (state.isLoading) CircularProgressIndicator(Modifier.padding(start = 8.dp))
        }
        state.errorMessage?.let { message ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message.resolve(), color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.catalog_retry)) }
            }
        }
    }
}

private val previewCountries = listOf(
    CountryOption(CountryRef("EMEA", "europe", "central-europe", "de"), "Deutschland"),
    CountryOption(CountryRef("EMEA", "europe", "central-europe", "at"), "Österreich"),
)

@ThemePreviews
@Composable
private fun CountryPickerPreview() = PreviewThemeWrapper {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CountryPicker(CountryChoiceState(previewCountries, previewCountries[0].ref), {}, {})
        CountryPicker(CountryChoiceState(previewCountries), {}, {})
        CountryPicker(CountryChoiceState(isLoading = true), {}, {})
        CountryPicker(CountryChoiceState(errorMessage = UiText(Res.string.countries_load_failed)), {}, {})
    }
}
