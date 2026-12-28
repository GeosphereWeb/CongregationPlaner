package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_empty_speakers
import congregationplaner.shared.generated.resources.directory_empty_speakers_filtered
import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.common.EmptyState
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** All filtered speakers in one list, whoever has not been here longest first; for inviting (CP-193). */
@Composable
internal fun SpeakerVisitList(
    state: ExternalDirectoryUiState,
    actions: ExternalDirectoryActions,
    isBusy: Boolean,
    listState: LazyListState,
    today: LocalDate,
) {
    val editor = state.editor
    val speakers = state.speakersByLastVisit
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        // Space below the last entry so that the FAB does not cover it.
        contentPadding = PaddingValues(bottom = FabClearance),
    ) {
        if (speakers.isEmpty()) {
            item {
                EmptyState(
                    stringResource(
                        if (state.isFiltered) {
                            Res.string.directory_empty_speakers_filtered
                        } else {
                            Res.string.directory_empty_speakers
                        },
                    ),
                )
            }
        }
        items(speakers, key = { "visit-${it.id}" }) { speaker ->
            SpeakerRow(
                speaker = speaker,
                badge = state.speakerBadge(speaker.id, today),
                selected = editor is ExternalDirectoryEditor.Speaker && editor.id == speaker.id,
                isBusy = isBusy,
                onSelect = { actions.onSelectSpeaker(speaker) },
                congregation = state.congregationName(speaker),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun SpeakerVisitListPreview() = PreviewThemeWrapper {
    SpeakerVisitList(
        state = previewDirectoryState.copy(
            visits = mapOf("s1" to SpeakerVisits(LocalDate(2027, 1, 10), 3)),
            sortByLastVisit = true,
        ),
        actions = ExternalDirectoryActions(),
        isBusy = false,
        listState = rememberLazyListState(),
        today = previewToday,
    )
}
