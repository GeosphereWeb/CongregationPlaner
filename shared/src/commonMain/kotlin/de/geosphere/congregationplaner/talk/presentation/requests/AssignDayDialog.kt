package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_assign_day
import congregationplaner.shared.generated.resources.request_no_free_day
import congregationplaner.shared.generated.resources.weekdays_short
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.calendar.MonthCalendar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Picks a free day for a request without a day, as a list or as a month calendar. */
@Composable
internal fun AssignDayDialog(
    slots: List<TalkSlot>,
    today: LocalDate,
    error: String?,
    onPick: (TalkSlot) -> Unit,
    onDismiss: () -> Unit,
    initialView: AssignView = AssignView.LIST,
    onDismissError: () -> Unit = {},
) {
    var view by remember { mutableStateOf(initialView) }
    SidePage(
        title = stringResource(Res.string.request_assign_day),
        onDismiss = onDismiss,
        errorMessage = error,
        onDismissError = onDismissError,
        actions = {
            PageCancelButton(onClick = onDismiss)
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ViewSwitch(view) { view = it }
            if (slots.isEmpty()) Text(stringResource(Res.string.request_no_free_day))
            when (view) {
                AssignView.LIST ->
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        slots.forEach { slot -> DayRow(slot, onPick) }
                    }
                AssignView.CALENDAR -> AssignCalendar(slots, today, onPick)
            }
        }
    }
}

/** One free day as a full-width row; a tap assigns it. */
@Composable
private fun DayRow(slot: TalkSlot, onPick: (TalkSlot) -> Unit) {
    Text(
        slot.date.toDisplayText(stringArrayResource(Res.array.weekdays_short)),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NightColors.Surface)
            .border(1.dp, NightColors.Border, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button) { onPick(slot) }
            .padding(horizontal = 14.dp, vertical = 14.dp),
    )
}

@Composable
private fun ViewSwitch(selected: AssignView, onSelect: (AssignView) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        AssignView.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, AssignView.entries.size),
                label = { Text(stringResource(option.label)) },
            )
        }
    }
}

@Composable
private fun AssignCalendar(slots: List<TalkSlot>, today: LocalDate, onPick: (TalkSlot) -> Unit) {
    val months = remember(slots, today) { calendarMonths(slots, today) } ?: return
    var shown by remember(months) { mutableStateOf(months.start) }
    val previous = months.previous(shown)
    val next = months.next(shown)
    MonthCalendar(
        month = shown,
        highlighted = slots.freeDays(),
        today = today,
        onPick = { date -> slots.slotOn(date)?.let(onPick) },
        onPrevious = previous?.let { { shown = it } },
        onNext = next?.let { { shown = it } },
    )
}

private val previewToday = LocalDate(2026, 11, 29)
private val previewSlots = listOf(
    TalkSlot(LocalDate(2026, 12, 6), LocalTime(10, 0)),
    TalkSlot(LocalDate(2026, 12, 20), LocalTime(10, 0)),
    TalkSlot(LocalDate(2027, 1, 3), LocalTime(10, 0)),
)

@ThemePreviews
@Composable
private fun AssignDayListPreview() = PreviewThemeWrapper {
    AssignDayDialog(previewSlots, previewToday, null, {}, {})
}

@ThemePreviews
@Composable
private fun AssignDayCalendarPreview() = PreviewThemeWrapper {
    AssignDayDialog(previewSlots, previewToday, null, {}, {}, AssignView.CALENDAR)
}

@ThemePreviews
@Composable
private fun AssignDayEmptyCalendarPreview() = PreviewThemeWrapper {
    AssignDayDialog(emptyList(), previewToday, "Speichern fehlgeschlagen.", {}, {}, AssignView.CALENDAR)
}
