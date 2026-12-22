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
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors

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
                if (congregation.isNew) "Neue Versammlung" else "Versammlung bearbeiten",
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = congregation.name,
                onValueChange = { onChange(congregation.copy(name = it)) },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (canEditMeetingTimes) {
                MeetingTimesFields(congregation, onChange)
            } else {
                Text(
                    "Die Zusammenkunftszeiten pflegt der Versammlungsadmin der Versammlung.",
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
            "Zeiten ${rememberCurrentYear()} (gelten auch für Jahre ohne Abweichung)",
            style = MaterialTheme.typography.titleSmall,
        )
        WeekdaySelector(
            label = "Wochentag der Zusammenkunft unter der Woche",
            weekday = congregation.midweekMeetingWeekday,
            onWeekdayChange = { onChange(congregation.copy(midweekMeetingWeekday = it)) },
        )
        MeetingTimeInput(
            label = "Uhrzeit der Zusammenkunft unter der Woche",
            time = congregation.midweekMeetingTime,
            onTimeChange = { onChange(congregation.copy(midweekMeetingTime = it)) },
        )
        WeekdaySelector(
            label = "Wochentag der Wochenend-Zusammenkunft",
            weekday = congregation.weekendMeetingWeekday,
            onWeekdayChange = { onChange(congregation.copy(weekendMeetingWeekday = it)) },
        )
        MeetingTimeInput(
            label = "Uhrzeit der Wochenend-Zusammenkunft",
            time = congregation.weekendMeetingTime,
            onTimeChange = { onChange(congregation.copy(weekendMeetingTime = it)) },
        )
        YearlyMeetingTimesEditor(congregation, onChange)
        EventHorizonInput(congregation.eventHorizon) { onChange(congregation.copy(eventHorizon = it)) }
        OutlinedTextField(
            value = congregation.hallAddress,
            onValueChange = { onChange(congregation.copy(hallAddress = it)) },
            label = { Text("Adresse des Königreichssaals") },
            supportingText = { Text("Steht als Ort im Kalendertermin für Redner, z. B. für die Navigation.") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
    }
}
