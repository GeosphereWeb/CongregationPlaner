package de.geosphere.congregationplaner.talk.presentation.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate

/**
 * Auswahl aus der Vortragsliste mit Suche nach Nummer oder Titel; nicht aktive Vorträge sind nicht wählbar.
 * Vorgeschlagen werden zuerst die Vorträge, die am längsten nicht eingeplant sind; Vorträge, die der Stichtag aus
 * [usage] sperrt, lassen sich einblenden. Steht der Vortrag nicht in der Liste, trägt [onFreeEntry] den Suchtext als
 * Titel ohne Nummer ein. Mit [today] zeigt jede Zeile Farbe und Chip „wie lange her“ (CP-191); ohne Nutzungsdaten
 * bleibt [today] `null`, sonst stünde überall „nie“.
 */
@Composable
internal fun TalkPickerDialog(
    talks: List<Talk>,
    date: LocalDate,
    onSelect: (Talk) -> Unit,
    onDismiss: () -> Unit,
    onFreeEntry: (String) -> Unit = {},
    usage: PlanningUsage = PlanningUsage(),
    today: LocalDate? = null,
) {
    var query by remember { mutableStateOf("") }
    var showBlocked by remember { mutableStateOf(false) }
    val matches = remember(talks, query, date) { talks.matching(query, date) }
    val suggestions = remember(matches, usage, showBlocked) { matches.suggested(usage, showBlocked) }
    val blockedCount = remember(matches, usage) { matches.count { usage.isTalkBlocked(it.number) } }
    val freeTitle = freeEntryOf(query, TalkSlot.MAX_TALK_TITLE_LENGTH)
    SidePage(
        title = "Vortrag wählen",
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
            freeTitle?.let { title -> PageConfirmButton("„$title“ frei eintragen", onClick = { onFreeEntry(title) }) }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Nummer oder Titel suchen") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (blockedCount > 0) ShowBlockedToggle(blockedCount, showBlocked) { showBlocked = it }
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (suggestions.isEmpty()) item { Text("Kein passender freier Vortrag gefunden.") }
                items(suggestions, key = { it.item.number }) { suggestion ->
                    SuggestionRow(
                        label = suggestion.item.label(date),
                        note = suggestion.note,
                        blocked = suggestion.blocked,
                        badge = today?.let { usage.talkBadge(suggestion.item.number, it) },
                        onClick = { onSelect(suggestion.item) },
                    )
                }
            }
        }
    }
}

/** Der Chip „wie lange her“ für den Vortrag [number] aus derselben Nutzung, nach der auch sortiert wird (CP-191). */
internal fun PlanningUsage.talkBadge(number: Int, today: LocalDate): RecencyBadge =
    recencyBadgeOf(talkLastPlanned[number], talkHeldCount[number] ?: 0, today)

@ThemePreviews
@Composable
private fun TalkPickerDialogPreview() = PreviewThemeWrapper {
    TalkPickerDialog(
        talks = listOf(
            Talk(1, "Beispielvortrag"),
            Talk(2, "Weiterer Vortrag"),
            Talk(3, listOf(TalkVersion("Zurückgezogen", validTo = LocalDate(2000, 1, 1)))),
        ),
        date = LocalDate(2026, 12, 6),
        onSelect = {},
        onDismiss = {},
        usage = PlanningUsage(
            settings = TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1)),
            talkLastPlanned = mapOf(1 to LocalDate(2026, 3, 1), 2 to LocalDate(2023, 5, 7)),
            talkHeldCount = mapOf(1 to 4, 2 to 1),
        ),
        today = LocalDate(2026, 11, 25),
    )
}
