package de.geosphere.congregationplaner.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * A month as a grid from Monday; only [highlighted] days are filled and clickable, [today] gets a ring.
 * A `null` [onPrevious] or [onNext] disables that arrow.
 */
@Composable
fun MonthCalendar(
    month: YearMonth,
    highlighted: Set<LocalDate>,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onPrevious?.invoke() },
                modifier = Modifier.semantics { contentDescription = "Vorheriger Monat" },
                enabled = onPrevious != null,
            ) { Text("‹") }
            Text(
                month.germanTitle(),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            TextButton(
                onClick = { onNext?.invoke() },
                modifier = Modifier.semantics { contentDescription = "Nächster Monat" },
                enabled = onNext != null,
            ) { Text("›") }
        }
        Row(Modifier.fillMaxWidth()) {
            WEEKDAY_HEADERS.forEach { name ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        monthGrid(month).chunked(WEEKDAY_HEADERS.size).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        date?.let { DayCell(it, it in highlighted, it == today, onPick) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, isHighlighted: Boolean, isToday: Boolean, onPick: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // The ring sits outside the fill with a gap, so it stays visible on a highlighted day.
    var cell = Modifier.fillMaxWidth().aspectRatio(1f)
    if (isToday) cell = cell.border(2.dp, colors.tertiary, CircleShape)
    cell = cell.padding(3.dp).clip(CircleShape).semantics { contentDescription = date.dayDescription(isHighlighted) }
    cell = if (isHighlighted) {
        cell.background(colors.primary).clickable(onClickLabel = "Zuweisen", role = Role.Button) { onPick(date) }
    } else {
        cell
    }
    Box(cell, contentAlignment = Alignment.Center) {
        Text(
            date.day.toString(),
            Modifier.clearAndSetSemantics {},
            color = if (isHighlighted) colors.onPrimary else colors.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@ThemePreviews
@Composable
private fun MonthCalendarPreview() = PreviewThemeWrapper {
    MonthCalendar(
        month = YearMonth(2026, 11),
        highlighted = setOf(LocalDate(2026, 11, 29), LocalDate(2026, 11, 15)),
        today = LocalDate(2026, 11, 29),
        onPick = {},
        onPrevious = {},
        onNext = {},
    )
}

@ThemePreviews
@Composable
private fun MonthCalendarWithoutPagingPreview() = PreviewThemeWrapper {
    MonthCalendar(
        month = YearMonth(2026, 12),
        highlighted = setOf(LocalDate(2026, 12, 6)),
        today = LocalDate(2026, 11, 29),
        onPick = {},
        onPrevious = null,
        onNext = null,
    )
}
