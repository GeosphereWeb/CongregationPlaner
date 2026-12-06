package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.geosphere.congregationplaner.talk.presentation.common.dateFromPickerMillis
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.talk.presentation.common.toPickerMillis
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TalkDateInput(date: LocalDate, label: String = "Datum", onDateChange: (LocalDate) -> Unit) {
    var showDatePicker by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = date.toDisplayText(),
        onValueChange = {},
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
        readOnly = true,
        supportingText = { Text("Tippen, um ein Datum auszuwählen.") },
        trailingIcon = { TextButton(onClick = { showDatePicker = true }) { Text("Wählen") } },
        singleLine = true,
    )

    if (showDatePicker) {
        // Das Datum wird als UTC-Mitternacht gelesen und geschrieben, damit die Zeitzone das Datum nicht verschiebt.
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toPickerMillis(),
        )
        SidePage(
            title = label,
            onDismiss = { showDatePicker = false },
            actions = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateChange(dateFromPickerMillis(millis))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Übernehmen")
                }
            },
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) { DatePicker(state = datePickerState) }
        }
    }
}

@ThemePreviews
@Composable
private fun TalkDateInputPreview() = PreviewThemeWrapper {
    TalkDateInput(date = LocalDate(2026, 10, 25), onDateChange = {})
}
