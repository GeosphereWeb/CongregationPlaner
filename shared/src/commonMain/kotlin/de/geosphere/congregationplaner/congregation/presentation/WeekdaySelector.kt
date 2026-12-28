package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_invalid_weekday
import congregationplaner.shared.generated.resources.weekdays
import de.geosphere.congregationplaner.ui.field.DropdownField
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WeekdaySelector(label: String, weekday: Int, onWeekdayChange: (Int) -> Unit) {
    val names = stringArrayResource(Res.array.weekdays)
    DropdownField(
        label = label,
        value = weekdayName(weekday),
        options = (1..7).toList(),
        optionText = { names.getOrElse(it - 1) { "" } },
        onSelect = onWeekdayChange,
    )
}

/** Name of the ISO [weekday] (1 = Monday) from [names], [invalid] for anything else. */
internal fun weekdayName(weekday: Int, names: List<String>, invalid: String): String =
    names.getOrNull(weekday - 1) ?: invalid

@Composable
internal fun weekdayName(weekday: Int): String = weekdayName(
    weekday,
    stringArrayResource(Res.array.weekdays),
    stringResource(Res.string.cong_invalid_weekday),
)
