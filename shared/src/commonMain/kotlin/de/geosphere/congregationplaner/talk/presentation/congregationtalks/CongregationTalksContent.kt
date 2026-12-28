package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_none_found
import congregationplaner.shared.generated.resources.catalog_pause_failed
import congregationplaner.shared.generated.resources.catalog_search
import congregationplaner.shared.generated.resources.catalog_search_hint
import congregationplaner.shared.generated.resources.catalog_unavailable
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.di.CongregationTalksGraph
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseActions
import de.geosphere.congregationplaner.talk.presentation.common.TalkPausePage
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CongregationTalksRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<CongregationTalksGraph>().congregationTalksViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    val state by viewModel.uiState.collectAsState()
    CongregationTalksContent(
        state = state,
        actions = CongregationTalksActions(
            onQueryChange = viewModel::onQueryChange,
            onSwitch = viewModel::onSwitch,
            onOpenPause = viewModel::onOpenPause,
            onDismissError = viewModel::dismissError,
            pause = TalkPauseActions(
                onFromChange = viewModel::onPauseFromChange,
                onToChange = viewModel::onPauseToChange,
                onSave = viewModel::onSavePause,
                onClose = viewModel::onClosePause,
                onDismissError = viewModel::dismissError,
            ),
        ),
    )
}

/** What the "talks" area can trigger. */
internal data class CongregationTalksActions(
    val onQueryChange: (String) -> Unit = {},
    val onSwitch: (number: Int, on: Boolean) -> Unit = { _, _ -> },
    val onOpenPause: (number: Int) -> Unit = {},
    val onDismissError: () -> Unit = {},
    val pause: TalkPauseActions = TalkPauseActions(),
)

/** Search field and the talks of the country list; a switch exists only for talks valid in the country today. */
@Composable
internal fun CongregationTalksContent(
    state: CongregationTalksUiState,
    actions: CongregationTalksActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.errorMessage?.takeIf { state.editor == null }?.let { ErrorBanner(it.resolve(), actions.onDismissError) }
        OutlinedTextField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            label = { Text(stringResource(Res.string.catalog_search)) },
            supportingText = { Text(stringResource(Res.string.catalog_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            state.isLoading -> LoadingState()
            state.rows.isEmpty() -> EmptyState(stringResource(Res.string.catalog_none_found))
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.rows, key = { it.number }) { row -> CongregationTalkItem(row, actions) }
            }
        }
    }
    state.editor?.let { TalkPausePage(it, state.today, actions.pause, state.errorMessage?.resolve()) }
}

@Composable
private fun CongregationTalkItem(row: CongregationTalkRow, actions: CongregationTalksActions) {
    SelectableListCard(
        selected = false,
        onSelect = { if (row.pause != null) actions.onOpenPause(row.number) },
        onDelete = {},
        actionsEnabled = true,
        canDelete = false,
    ) {
        // SelectableListCard only adds a trailing 4 dp spacer without actions: 8 dp more matches the 12 dp start.
        Row(
            modifier = Modifier.padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(row.heading, style = MaterialTheme.typography.titleMedium)
                row.supporting?.let { Text(it.resolve(), style = MaterialTheme.typography.bodyMedium) }
            }
            if (row.availableInCountry) {
                AppSwitch(checked = row.pause == null, onCheckedChange = { on -> actions.onSwitch(row.number, on) })
            } else {
                Text(
                    stringResource(Res.string.catalog_unavailable),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun CongregationTalksContentPreview() = PreviewThemeWrapper {
    val talks = listOf(
        Talk(12, "Gottes Wort ist lebendig"),
        Talk(13, "Wie man echtes Glück findet").copy(congregationPause = TalkPause(to = LocalDate(2027, 5, 31))),
        Talk(14, "Was die Bibel über Frieden sagt").copy(congregationPause = TalkPause()),
        Talk(15, listOf(TalkVersion("Ein zurückgezogener Vortrag", validTo = LocalDate(2020, 1, 1)))),
        Talk(16, "Ein Vortrag mit Landespause").copy(pause = TalkPause(from = LocalDate(2027, 6, 1))),
    )
    val today = LocalDate(2027, 2, 7)
    CongregationTalksContent(
        state = CongregationTalksUiState(
            talks = talks,
            today = today,
            isLoading = false,
            canPlan = true,
            rows = congregationTalkRows(talks, today, ""),
        ),
        actions = CongregationTalksActions(),
    )
}

@ThemePreviews
@Composable
private fun CongregationTalksEmptyPreview() = PreviewThemeWrapper {
    CongregationTalksContent(
        state = CongregationTalksUiState(query = "999", isLoading = false, canPlan = true),
        actions = CongregationTalksActions(),
    )
}

@ThemePreviews
@Composable
private fun CongregationTalksErrorPreview() = PreviewThemeWrapper {
    val talks = listOf(Talk(12, "Gottes Wort ist lebendig"))
    val today = LocalDate(2027, 2, 7)
    CongregationTalksContent(
        state = CongregationTalksUiState(
            talks = talks,
            today = today,
            isLoading = false,
            canPlan = true,
            errorMessage = UiText(Res.string.catalog_pause_failed),
            rows = congregationTalkRows(talks, today, ""),
        ),
        actions = CongregationTalksActions(),
    )
}
