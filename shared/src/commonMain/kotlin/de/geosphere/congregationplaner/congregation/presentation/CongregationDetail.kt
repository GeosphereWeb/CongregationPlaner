package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_midweek_value
import congregationplaner.shared.generated.resources.cong_select_or_create
import congregationplaner.shared.generated.resources.cong_weekend_value
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import org.jetbrains.compose.resources.stringResource

@Composable
@Suppress("LongParameterList")
internal fun CongregationDetail(
    congregation: CongregationMetadata?,
    canEdit: Boolean,
    canEditMeetingTimes: Boolean,
    onChange: (CongregationMetadata) -> Unit,
) {
    if (congregation == null) {
        DetailPlaceholder(stringResource(Res.string.cong_select_or_create))
    } else if (!canEdit) {
        CongregationSummary(congregation)
    } else {
        CongregationEditor(
            congregation = congregation,
            canEditMeetingTimes = canEditMeetingTimes,
            onChange = onChange,
        )
    }
}

@Composable
private fun CongregationSummary(congregation: CongregationMetadata) {
    Card(modifier = Modifier.fillMaxWidth(), colors = nightCardColors()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(congregation.name, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    Res.string.cong_midweek_value,
                    weekdayName(congregation.midweekMeetingWeekday),
                    congregation.midweekMeetingTime.toString(),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                stringResource(
                    Res.string.cong_weekend_value,
                    weekdayName(congregation.weekendMeetingWeekday),
                    congregation.weekendMeetingTime.toString(),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun CongregationDetailReadOnlyPreview() = PreviewThemeWrapper {
    CongregationDetail(
        congregation = previewCongregations.first(),
        canEdit = false,
        canEditMeetingTimes = false,
        onChange = {},
    )
}

@ThemePreviews
@Composable
private fun CongregationDetailPreview() = PreviewThemeWrapper {
    CongregationDetail(
        congregation = previewCongregations.first(),
        canEdit = true,
        canEditMeetingTimes = true,
        onChange = {},
    )
}
