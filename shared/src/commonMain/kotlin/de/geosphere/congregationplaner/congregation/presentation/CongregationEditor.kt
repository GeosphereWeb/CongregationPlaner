package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_edit
import congregationplaner.shared.generated.resources.cong_hall_address
import congregationplaner.shared.generated.resources.cong_hall_hint
import congregationplaner.shared.generated.resources.cong_midweek_day
import congregationplaner.shared.generated.resources.cong_midweek_time
import congregationplaner.shared.generated.resources.cong_new
import congregationplaner.shared.generated.resources.cong_times_admin
import congregationplaner.shared.generated.resources.cong_times_year
import congregationplaner.shared.generated.resources.cong_weekend_day
import congregationplaner.shared.generated.resources.cong_weekend_time
import congregationplaner.shared.generated.resources.name
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import org.jetbrains.compose.resources.stringResource

@Composable
@Suppress("LongParameterList")
internal fun CongregationEditor(
    congregation: CongregationMetadata,
    canEditMeetingTimes: Boolean,
    onChange: (CongregationMetadata) -> Unit,
) {
    Card(colors = nightCardColors()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (congregation.isNew) stringResource(Res.string.cong_new) else stringResource(Res.string.cong_edit),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = congregation.name,
                onValueChange = { onChange(congregation.copy(name = it)) },
                label = { Text(stringResource(Res.string.name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (canEditMeetingTimes) {
                MeetingTimesFields(congregation, onChange)
            } else {
                Text(
                    stringResource(Res.string.cong_times_admin),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun CongregationEditorPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CongregationEditor(
            congregation = previewCongregations.first().copy(hallAddress = "Hauptstr. 1, 12345 Musterstadt"),
            canEditMeetingTimes = true,
            onChange = {},
        )
        CongregationEditor(congregation = previewCongregations.first(), canEditMeetingTimes = true, onChange = {})
    }
}

@Composable
private fun MeetingTimesFields(congregation: CongregationMetadata, onChange: (CongregationMetadata) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.cong_times_year, rememberCurrentYear().toString()),
            style = MaterialTheme.typography.titleSmall,
        )
        WeekdaySelector(
            label = stringResource(Res.string.cong_midweek_day),
            weekday = congregation.midweekMeetingWeekday,
            onWeekdayChange = { onChange(congregation.copy(midweekMeetingWeekday = it)) },
        )
        MeetingTimeInput(
            label = stringResource(Res.string.cong_midweek_time),
            time = congregation.midweekMeetingTime,
            onTimeChange = { onChange(congregation.copy(midweekMeetingTime = it)) },
        )
        WeekdaySelector(
            label = stringResource(Res.string.cong_weekend_day),
            weekday = congregation.weekendMeetingWeekday,
            onWeekdayChange = { onChange(congregation.copy(weekendMeetingWeekday = it)) },
        )
        MeetingTimeInput(
            label = stringResource(Res.string.cong_weekend_time),
            time = congregation.weekendMeetingTime,
            onTimeChange = { onChange(congregation.copy(weekendMeetingTime = it)) },
        )
        YearlyMeetingTimesEditor(congregation, onChange)
        EventHorizonInput(congregation.eventHorizon) { onChange(congregation.copy(eventHorizon = it)) }
        OutlinedTextField(
            value = congregation.hallAddress,
            onValueChange = { onChange(congregation.copy(hallAddress = it)) },
            label = { Text(stringResource(Res.string.cong_hall_address)) },
            supportingText = { Text(stringResource(Res.string.cong_hall_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
    }
}
