package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_apply
import congregationplaner.shared.generated.resources.planning_choose
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingTimeInput(label: String, time: LocalTime, onTimeChange: (LocalTime) -> Unit) {
    var showTimePicker by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = time.toInputValue(),
        onValueChange = {},
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().clickable { showTimePicker = true },
        readOnly = true,
        trailingIcon = {
            TextButton(onClick = { showTimePicker = true }) {
                Text(stringResource(Res.string.planning_choose))
            }
        },
        singleLine = true,
    )

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true,
        )
        SidePage(
            title = label,
            onDismiss = { showTimePicker = false },
            actions = {
                PageCancelButton(onClick = { showTimePicker = false })
                PageConfirmButton(stringResource(Res.string.planning_apply), onClick = {
                    onTimeChange(LocalTime(timePickerState.hour, timePickerState.minute))
                    showTimePicker = false
                })
            },
        ) {
            // Vertical so that the clock dial is fully visible even in the narrow right column.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TimePicker(state = timePickerState, layoutType = TimePickerLayoutType.Vertical)
            }
        }
    }
}

internal fun LocalTime.toInputValue(): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

@ThemePreviews
@Composable
private fun MeetingTimeInputPreview() = PreviewThemeWrapper {
    MeetingTimeInput(
        label = "Uhrzeit der Zusammenkunft",
        time = LocalTime(19, 0),
        onTimeChange = {},
    )
}
