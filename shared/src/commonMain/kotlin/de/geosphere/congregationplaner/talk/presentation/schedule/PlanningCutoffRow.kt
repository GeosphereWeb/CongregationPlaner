package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_apply
import congregationplaner.shared.generated.resources.planning_cutoff_remove
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.presentation.common.dateFromPickerMillis
import de.geosphere.congregationplaner.talk.presentation.common.toPickerMillis
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The cut-off dates of the planning assistant above the slot list: speakers and talks scheduled from this day on are
 * not suggested. A tap opens the date picker; there the cut-off date can also be removed.
 */
@Composable
internal fun PlanningCutoffRow(
    settings: TalkPlanningSettings,
    onSpeakerFreeSinceChange: (LocalDate?) -> Unit,
    onTalkFreeSinceChange: (LocalDate?) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CutoffChip(
            speakerCutoffLabel(settings.speakerFreeSince).resolve(),
            settings.speakerFreeSince,
            onSpeakerFreeSinceChange,
        )
        CutoffChip(
            talkCutoffLabel(settings.talkFreeSince).resolve(),
            settings.talkFreeSince,
            onTalkFreeSinceChange,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CutoffChip(label: String, date: LocalDate?, onChange: (LocalDate?) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    AssistChip(onClick = { showPicker = true }, label = { Text(label, fontSize = 11.sp) })
    if (showPicker) {
        // The date is read and written as UTC midnight so that the time zone does not shift the date.
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.toPickerMillis())
        SidePage(
            title = label,
            onDismiss = { showPicker = false },
            actions = {
                PageCancelButton(text = stringResource(Res.string.planning_cutoff_remove), onClick = {
                    onChange(null)
                    showPicker = false
                })
                PageConfirmButton(stringResource(Res.string.planning_apply), onClick = {
                    state.selectedDateMillis?.let { onChange(dateFromPickerMillis(it)) }
                    showPicker = false
                })
            },
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) { DatePicker(state = state) }
        }
    }
}

@ThemePreviews
@Composable
private fun PlanningCutoffRowPreview() = PreviewThemeWrapper {
    PlanningCutoffRow(
        settings = TalkPlanningSettings(speakerFreeSince = LocalDate(2025, 11, 1)),
        onSpeakerFreeSinceChange = {},
        onTalkFreeSinceChange = {},
    )
}
