package de.geosphere.congregationplaner.talk.presentation.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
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
import congregationplaner.shared.generated.resources.absence_picker_note
import congregationplaner.shared.generated.resources.filter_no_circuit
import congregationplaner.shared.generated.resources.picker_external_speakers
import congregationplaner.shared.generated.resources.picker_free_entry
import congregationplaner.shared.generated.resources.picker_no_free_external
import congregationplaner.shared.generated.resources.picker_no_free_member
import congregationplaner.shared.generated.resources.picker_own_speakers
import congregationplaner.shared.generated.resources.picker_search_name
import congregationplaner.shared.generated.resources.planning_choose_speaker
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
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
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the speaker selection; bundled so that the composables keep manageable signatures. */
internal data class SpeakerActions(
    val onSelectMember: (MemberRef?) -> Unit = {},
    val onSelectExternal: (ExternalSpeaker?) -> Unit = {},
    /** Enters a speaker who is in no list with the search text as name. */
    val onFreeSpeaker: (String) -> Unit = {},
)

/**
 * Selection of the speaker: own speakers (only with the permission to read members) and external speakers from the
 * directory maintained in the own administration. Suggested first are the speakers not scheduled for the longest;
 * speakers blocked by the cut-off date from [usage] can be shown. The external speakers are already restricted to the
 * selected talk (see [offering]). With [today] external speakers show colour and chip "how long not here" (CP-193).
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
    absentIds: Set<String> = emptySet(),
    initialQuery: String = "",
) {
    var query by remember { mutableStateOf(initialQuery) }
    var showBlocked by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(DirectoryFilter()) }
    val directory = rememberPickerDirectory(externalSpeakers)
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
    SidePage(
        title = stringResource(Res.string.planning_choose_speaker),
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
            freeEntryOf(query, TalkSlot.MAX_PERSON_NAME_LENGTH)?.let { name ->
                PageConfirmButton(stringResource(Res.string.picker_free_entry, name), onClick = {
                    actions.onFreeSpeaker(name)
                })
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(Res.string.picker_search_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            PlaceFilter(directory, activeFilter) { filter = it }
            if (blockedCount > 0) ShowBlockedToggle(blockedCount, showBlocked) { showBlocked = it }
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (activeFilter.showsMembers(canViewMembers)) memberRows(memberSuggestions, absentIds, actions)
                externalRows(externalSuggestions, usage, today, actions)
            }
        }
    }
}

@Composable
private fun rememberPickerDirectory(externalSpeakers: List<ExternalSpeaker>): ExternalDirectory {
    val noCircuit = stringResource(Res.string.filter_no_circuit)
    return remember(externalSpeakers, noCircuit) { externalSpeakers.pickerDirectory(noCircuit) }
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

/** The own speakers of the selection; absent ones are shown, but cannot be chosen. */
private fun LazyListScope.memberRows(
    suggestions: List<Suggestion<MemberRef>>,
    absentIds: Set<String>,
    actions: SpeakerActions,
) {
    item { SectionTitle(stringResource(Res.string.picker_own_speakers)) }
    if (suggestions.isEmpty()) item { Text(stringResource(Res.string.picker_no_free_member)) }
    items(suggestions, key = { "member-${it.item.memberId}" }) { suggestion ->
        val absent = suggestion.item.memberId in absentIds
        SuggestionRow(
            label = suggestion.item.displayName,
            note = if (absent) stringResource(Res.string.absence_picker_note) else suggestion.note.resolve(),
            blocked = suggestion.blocked,
            enabled = !absent,
        ) {
            actions.onSelectMember(suggestion.item)
        }
    }
}

/** The external speakers of the selection, with chip "how long not here" as soon as [today] is known. */
private fun LazyListScope.externalRows(
    suggestions: List<Suggestion<ExternalSpeaker>>,
    usage: PlanningUsage,
    today: LocalDate?,
    actions: SpeakerActions,
) {
    item { SectionTitle(stringResource(Res.string.picker_external_speakers)) }
    if (suggestions.isEmpty()) item { Text(stringResource(Res.string.picker_no_free_external)) }
    items(suggestions, key = { "external-${it.item.id}" }) { suggestion ->
        SuggestionRow(
            label = suggestion.item.displayName,
            note = suggestion.note.resolve(),
            blocked = suggestion.blocked,
            badge = today?.let { usage.externalBadge(suggestion.item.id, it) },
        ) {
            actions.onSelectExternal(suggestion.item)
        }
    }
}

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
