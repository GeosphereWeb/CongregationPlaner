package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_days
import congregationplaner.shared.generated.resources.cong_horizon_hint
import congregationplaner.shared.generated.resources.cong_months
import congregationplaner.shared.generated.resources.cong_period
import congregationplaner.shared.generated.resources.cong_special_events
import de.geosphere.congregationplaner.congregation.domain.model.EventHorizon
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import org.jetbrains.compose.resources.stringResource

/** Period of the home page: a number and "days" or "months" (ADR-0037). */
@Composable
internal fun EventHorizonInput(horizon: EventHorizon, onChange: (EventHorizon) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.cong_special_events), style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = horizon.amountText,
                onValueChange = { onChange(horizon.withAmountText(it)) },
                label = { Text(stringResource(Res.string.cong_period)) },
                isError = !horizon.isValid,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(120.dp),
            )
            EventHorizon.Unit.entries.forEach { unit ->
                AppFilterChip(
                    selected = horizon.unit == unit,
                    onClick = { onChange(horizon.copy(unit = unit)) },
                    label = {
                        val name = when (unit) {
                            EventHorizon.Unit.DAYS -> Res.string.cong_days
                            EventHorizon.Unit.MONTHS -> Res.string.cong_months
                        }
                        Text(stringResource(name))
                    },
                )
            }
        }
        Text(
            stringResource(
                Res.string.cong_horizon_hint,
                EventHorizon.MAX_DAYS.toString(),
                EventHorizon.MAX_MONTHS.toString(),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = if (horizon.isValid) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            },
        )
    }
}

@ThemePreviews
@Composable
private fun EventHorizonInputPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EventHorizonInput(EventHorizon(), onChange = {})
        EventHorizonInput(EventHorizon(400, EventHorizon.Unit.DAYS), onChange = {})
    }
}
