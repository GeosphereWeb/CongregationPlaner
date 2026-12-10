package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.field.DropdownField

@Composable
internal fun WeekdaySelector(label: String, weekday: Int, onWeekdayChange: (Int) -> Unit) {
    DropdownField(
        label = label,
        value = weekdayName(weekday),
        options = WEEKDAYS,
        optionText = { it.second },
        onSelect = { onWeekdayChange(it.first) },
    )
}

internal fun weekdayName(weekday: Int): String = WEEKDAYS.firstOrNull { it.first == weekday }?.second ?: "Ungültig"

private val WEEKDAYS = listOf(
    1 to "Montag",
    2 to "Dienstag",
    3 to "Mittwoch",
    4 to "Donnerstag",
    5 to "Freitag",
    6 to "Samstag",
    7 to "Sonntag",
)

@ThemePreviews
@Composable
private fun WeekdaySelectorPreview() = PreviewThemeWrapper {
    WeekdaySelector(
        label = "Wochentag der Zusammenkunft",
        weekday = 3,
        onWeekdayChange = {},
    )
}
