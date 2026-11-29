package de.geosphere.congregationplaner.talk.presentation.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import de.geosphere.congregationplaner.talk.presentation.directory.CircuitAndCongregationFilter
import de.geosphere.congregationplaner.talk.presentation.directory.DirectoryFilter
import de.geosphere.congregationplaner.talk.presentation.directory.DirectoryFilterActions
import de.geosphere.congregationplaner.talk.presentation.directory.toggleCircuit
import de.geosphere.congregationplaner.talk.presentation.directory.toggleCongregation
import de.geosphere.congregationplaner.talk.presentation.directory.within
import de.geosphere.congregationplaner.talk.presentation.directory.withoutCircuits
import de.geosphere.congregationplaner.talk.presentation.directory.withoutCongregations
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import kotlinx.datetime.LocalDate

/** Callbacks der Redner-Auswahl; gebündelt, damit die Composables überschaubare Signaturen behalten. */
internal data class SpeakerActions(
    val onSelectMember: (MemberRef?) -> Unit = {},
    val onSelectExternal: (ExternalSpeaker?) -> Unit = {},
    /** Trägt einen Redner, der in keiner Liste steht, mit dem Suchtext als Namen ein. */
    val onFreeSpeaker: (String) -> Unit = {},
)

/**
 * Auswahl des Redners: eigene Redner (nur mit der Berechtigung, die Mitglieder zu lesen) und externe Redner aus dem
 * Verzeichnis, das in der eigenen Verwaltung gepflegt wird. Vorgeschlagen werden zuerst die Redner, die am längsten
 * nicht eingeplant sind; Redner, die der Stichtag aus [usage] sperrt, lassen sich einblenden. Die externen Redner sind
 * schon auf den gewählten Vortrag eingeschränkt (siehe [offering]). Mit [today] zeigen externe Redner Farbe und Chip
 * „wie lange nicht da“ (CP-193).
 */
@Composable
internal fun SpeakerPickerDialog(
    members: List<MemberRef>,
    externalSpeakers: List<ExternalSpeaker>,
    canViewMembers: Boolean,
    actions: SpeakerActions,
    onDismiss: () -> Unit,
    usage: PlanningUsage = PlanningUsage(),
    today: LocalDate? = null,
) {
    var query by remember { mutableStateOf("") }
    var showBlocked by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(DirectoryFilter()) }
    val directory = remember(externalSpeakers) { externalSpeakers.pickerDirectory() }
    // Places that left the offered speakers while the dialog is open stop filtering.
    val activeFilter = remember(filter, directory) { filter.within(directory) }
    val matchingMembers = remember(members, query, canViewMembers, activeFilter) {
        members.pickerMembers(query, canViewMembers, activeFilter)
    }
    val matchingExternal = remember(externalSpeakers, query, activeFilter) {
        externalSpeakers.pickerExternal(query, activeFilter)
    }
    val memberSuggestions = remember(matchingMembers, usage, showBlocked) {
        matchingMembers.suggestedMembers(usage, showBlocked)
    }
    val externalSuggestions = remember(matchingExternal, usage, showBlocked) {
        matchingExternal.suggestedExternal(usage, showBlocked)
    }
    val blockedCount = remember(matchingMembers, matchingExternal, usage) {
        matchingMembers.count { usage.isMemberBlocked(it.memberId) } +
            matchingExternal.count { usage.isExternalBlocked(it.id) }
    }
    val freeName = freeEntryOf(query, TalkSlot.MAX_PERSON_NAME_LENGTH)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Redner wählen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Name suchen") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                PlaceFilter(directory, activeFilter) { filter = it }
                if (blockedCount > 0) ShowBlockedToggle(blockedCount, showBlocked) { showBlocked = it }
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    if (activeFilter.showsMembers(canViewMembers)) {
                        item { SectionTitle("Eigene Redner") }
                        if (memberSuggestions.isEmpty()) item { Text("Kein freies Mitglied gefunden.") }
                        items(memberSuggestions, key = { "member-${it.item.memberId}" }) { suggestion ->
                            SuggestionRow(suggestion.item.displayName, suggestion.note, suggestion.blocked) {
                                actions.onSelectMember(suggestion.item)
                            }
                        }
                    }
                    externalRows(externalSuggestions, usage, today, actions)
                }
            }
        },
        confirmButton = {
            freeName?.let { name ->
                TextButton(onClick = { actions.onFreeSpeaker(name) }) { Text("„$name“ frei eintragen") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

/** Kreis and Versammlung menus over the places of the offered speakers; hidden when none is known. */
@Composable
private fun PlaceFilter(directory: ExternalDirectory, filter: DirectoryFilter, onChange: (DirectoryFilter) -> Unit) {
    if (directory.circuits.isEmpty()) return
    var congregationQuery by remember { mutableStateOf("") }
    CircuitAndCongregationFilter(
        directory = directory,
        filter = filter,
        congregationQuery = congregationQuery,
        actions = DirectoryFilterActions(
            onToggleCircuit = { onChange(filter.toggleCircuit(directory, it)) },
            onClearCircuits = { onChange(filter.withoutCircuits()) },
            onToggleCongregation = { onChange(filter.toggleCongregation(it)) },
            onClearCongregations = { onChange(filter.withoutCongregations()) },
            onSearchCongregations = { congregationQuery = it },
        ),
    )
}

/** Die externen Redner der Auswahl, mit Chip „wie lange nicht da“, sobald [today] bekannt ist. */
private fun LazyListScope.externalRows(
    suggestions: List<Suggestion<ExternalSpeaker>>,
    usage: PlanningUsage,
    today: LocalDate?,
    actions: SpeakerActions,
) {
    item { SectionTitle("Externe Redner") }
    if (suggestions.isEmpty()) item { Text("Kein freier externer Redner gefunden.") }
    items(suggestions, key = { "external-${it.item.id}" }) { suggestion ->
        SuggestionRow(
            label = suggestion.item.displayName,
            note = suggestion.note,
            blocked = suggestion.blocked,
            badge = today?.let { usage.externalBadge(suggestion.item.id, it) },
        ) {
            actions.onSelectExternal(suggestion.item)
        }
    }
}

/** Chip „wie lange nicht da“ eines externen Redners: letzter eingeplanter Tag und Zahl der Besuche (CP-193). */
internal fun PlanningUsage.externalBadge(id: String, today: LocalDate): RecencyBadge =
    recencyBadgeOf(externalLastPlanned[id], externalVisitCount[id] ?: 0, today)

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
}

@ThemePreviews
@Composable
private fun SpeakerPickerDialogPreview() = PreviewThemeWrapper {
    SpeakerPickerDialog(
        members = listOf(MemberRef("1", "Muster", "Max"), MemberRef("2", "Beispiel", "Ben")),
        externalSpeakers = previewExternalSpeakers,
        canViewMembers = true,
        actions = SpeakerActions(),
        onDismiss = {},
        usage = PlanningUsage(
            settings = TalkPlanningSettings(speakerFreeSince = LocalDate(2025, 6, 1)),
            memberLastPlanned = mapOf("1" to LocalDate(2026, 2, 1), "2" to LocalDate(2024, 10, 6)),
            externalLastPlanned = mapOf("e1" to LocalDate(2023, 6, 4)),
            externalVisitCount = mapOf("e1" to 2),
        ),
        today = LocalDate(2026, 11, 25),
    )
}

private val previewExternalSpeakers = listOf(
    ExternalSpeaker("e1", "Beispiel", "Tim", "Nord", congregationId = "g1", circuitId = "c1", circuitName = "Kreis 1"),
    ExternalSpeaker("e2", "Fremd", "Tom", "Süd", congregationId = "g2", circuitId = "c2", circuitName = "Kreis 2"),
)

/** Without directory places (e.g. speakers from slots only) the filter row stays hidden; no own speakers allowed. */
@ThemePreviews
@Composable
private fun SpeakerPickerDialogWithoutPlacesPreview() = PreviewThemeWrapper {
    SpeakerPickerDialog(
        members = emptyList(),
        externalSpeakers = listOf(ExternalSpeaker("e1", "Beispiel", "Tim", "Nord")),
        canViewMembers = false,
        actions = SpeakerActions(),
        onDismiss = {},
    )
}
