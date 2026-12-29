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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.picker_choose_talk
import congregationplaner.shared.generated.resources.picker_free_entry
import congregationplaner.shared.generated.resources.picker_no_talk
import congregationplaner.shared.generated.resources.picker_search_talk
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * Selection from the talk list with search by number or title; inactive talks cannot be selected.
 * Suggested first are the talks not scheduled for the longest; talks blocked by the cut-off date from [usage] can be
 * shown. If the talk is not in the list, [onFreeEntry] enters the search text as title without number. With [today]
 * every row shows colour and chip "how long ago" (CP-191); without usage data [today] stays `null`, otherwise
 * everything would say "nie".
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
    initialQuery: String = "",
) {
    var query by remember { mutableStateOf(initialQuery) }
    var showBlocked by remember { mutableStateOf(false) }
    val matches = remember(talks, query, date) { talks.matching(query, date) }
    val suggestions = remember(matches, usage, showBlocked) { matches.suggested(usage, showBlocked) }
    val blockedCount = remember(matches, usage) { matches.count { usage.isTalkBlocked(it.number) } }
    val freeTitle = freeEntryOf(query, TalkSlot.MAX_TALK_TITLE_LENGTH)
    SidePage(
        title = stringResource(Res.string.picker_choose_talk),
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
            freeTitle?.let { title ->
                PageConfirmButton(stringResource(Res.string.picker_free_entry, title), onClick = { onFreeEntry(title) })
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(Res.string.picker_search_talk)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (blockedCount > 0) ShowBlockedToggle(blockedCount, showBlocked) { showBlocked = it }
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (suggestions.isEmpty()) item { Text(stringResource(Res.string.picker_no_talk)) }
                items(suggestions, key = { it.item.number }) { suggestion ->
                    SuggestionRow(
                        label = suggestion.item.label(date),
                        note = suggestion.note.resolve(),
                        blocked = suggestion.blocked,
                        badge = today?.let { usage.talkBadge(suggestion.item.number, it) },
                        onClick = { onSelect(suggestion.item) },
                    )
                }
            }
        }
    }
}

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
