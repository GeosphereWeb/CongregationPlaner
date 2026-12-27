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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_apply
import congregationplaner.shared.generated.resources.planning_choose
import congregationplaner.shared.generated.resources.planning_date
import congregationplaner.shared.generated.resources.weekdays_short
import de.geosphere.congregationplaner.talk.presentation.common.dateFromPickerMillis
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.talk.presentation.common.toPickerMillis
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TalkDateInput(
    date: LocalDate,
    label: String = stringResource(Res.string.planning_date),
    onDateChange: (LocalDate) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = date.toDisplayText(stringArrayResource(Res.array.weekdays_short)),
        onValueChange = {},
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
        readOnly = true,
        trailingIcon = {
            TextButton(onClick = { showDatePicker = true }) { Text(stringResource(Res.string.planning_choose)) }
        },
        singleLine = true,
    )

    if (showDatePicker) {
        // The date is read and written as UTC midnight so that the time zone does not shift the date.
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toPickerMillis(),
        )
        SidePage(
            title = label,
            onDismiss = { showDatePicker = false },
            actions = {
                PageCancelButton(onClick = { showDatePicker = false })
                PageConfirmButton(stringResource(Res.string.planning_apply), onClick = {
                    datePickerState.selectedDateMillis?.let { millis -> onDateChange(dateFromPickerMillis(millis)) }
                    showDatePicker = false
                })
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
