package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.calendar.MonthCalendar
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Picks a free day for a request without a day, as a list or as a month calendar. */
@Composable
internal fun AssignDayDialog(
    slots: List<TalkSlot>,
    today: LocalDate,
    error: String?,
    onPick: (TalkSlot) -> Unit,
    onDismiss: () -> Unit,
    initialView: AssignView = AssignView.LIST,
) {
    var view by remember { mutableStateOf(initialView) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tag zuweisen") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ViewSwitch(view) { view = it }
                if (slots.isEmpty()) Text("Es gibt keinen freien Tag. Lege zuerst Termine an.")
                when (view) {
                    AssignView.LIST ->
                        slots.forEach { slot ->
                            TextButton(onClick = { onPick(slot) }) { Text(slot.date.toDisplayText()) }
                        }
                    AssignView.CALENDAR -> AssignCalendar(slots, today, onPick)
                }
                error?.let { Text(it, color = NightColors.Coral) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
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
                label = { Text(option.label) },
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
