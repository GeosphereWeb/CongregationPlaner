package de.geosphere.congregationplaner.talk.presentation.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkHistoryEntry
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.usecase.TalkHistoryRow
import de.geosphere.congregationplaner.talk.presentation.common.BlockedNotice
import de.geosphere.congregationplaner.talk.presentation.common.LockBadge
import de.geosphere.congregationplaner.talk.presentation.common.RecencyChip
import de.geosphere.congregationplaner.talk.presentation.common.RecencyStripe
import de.geosphere.congregationplaner.talk.presentation.common.rememberToday
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.ui.list.CollapsingHeaderColumn
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.ui.list.isAtStart
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import de.geosphere.congregationplaner.ui.pane.ListPaneHeader
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate

/** Callbacks der Historie; gebündelt, damit die Composables überschaubare Signaturen behalten. */
internal data class TalkHistoryActions(
    val onSelect: (Talk) -> Unit = {},
    val onSelectNumber: (Int) -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onGroupByFrequency: (Boolean) -> Unit = {},
    val onShowTiles: (Boolean) -> Unit = {},
    val onClose: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onCreateRequest: (RequestTarget) -> Unit = {},
)

@Composable
fun TalkHistoryScreen(
    viewModel: TalkHistoryViewModel,
    modifier: Modifier = Modifier,
    onCreateRequest: (RequestTarget) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    TalkHistoryContent(
        state = state,
        actions = TalkHistoryActions(
            onSelect = viewModel::selectTalk,
            onSelectNumber = viewModel::selectTalkNumber,
            onSearch = viewModel::search,
            onGroupByFrequency = viewModel::setGroupByFrequency,
            onShowTiles = viewModel::setShowTiles,
            onClose = viewModel::closeDetail,
            onDismissError = viewModel::dismissError,
            onCreateRequest = onCreateRequest,
        ),
        modifier = modifier,
    )
}

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun TalkHistoryContent(
    state: TalkHistoryUiState,
    actions: TalkHistoryActions,
    modifier: Modifier = Modifier,
    today: LocalDate = rememberToday(),
) {
    val navigator = rememberListDetailNavigation(state, onClose = actions.onClose)
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ListPaneHeader("Vortragshistorie")
        if (!state.canView) {
            NoPermissionState()
            return@Column
        }
        state.errorMessage?.let { message ->
            ErrorBanner(message, actions.onDismissError)
        }
        if (state.isLoading) {
            LoadingState()
            return@Column
        }
        CollapsingHeaderColumn(
            atListStart = { if (state.showsTiles) gridState.isAtStart() else listState.isAtStart() },
            header = { TalkHistoryHeader(state, actions) },
            forceVisible = state.isSearching,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                scaffoldState = navigator.scaffoldState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                listPane = {
                    AnimatedPane {
                        if (state.showsTiles) {
                            TalkHistoryTiles(state, actions, gridState, today)
                        } else {
                            TalkHistoryList(state, actions, listState, today)
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
                        DetailPane(
                            showBack = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] ==
                                PaneAdaptedValue.Hidden,
                            onBack = actions.onClose,
                        ) {
                            TalkHistoryDetail(state, actions.onCreateRequest, today)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun TalkHistoryHeader(state: TalkHistoryUiState, actions: TalkHistoryActions) {
    val extras = state.showsHeaderExtras
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (extras) Text("${state.neverHeldCount} von ${state.rows.size} Vorträgen wurden noch nie gehalten.")
        OutlinedTextField(
            value = state.query,
            onValueChange = actions.onSearch,
            label = { Text("Redner suchen") },
            supportingText = if (extras) {
                { Text("Ab dem zweiten Buchstaben: zeigt seine Vorträge und wann er sie gehalten hat") }
            } else {
                null
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!extras) return@Column
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppSwitch(checked = state.showTiles, onCheckedChange = actions.onShowTiles)
            Text("Als Kacheln")
        }
        if (!state.showTiles) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSwitch(checked = state.groupByFrequency, onCheckedChange = actions.onGroupByFrequency)
                Text("Nach Häufigkeit gruppieren")
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun TalkHistoryList(
    state: TalkHistoryUiState,
    actions: TalkHistoryActions,
    listState: LazyListState,
    today: LocalDate,
) {
    // Scrolling the search results closes the keyboard, so the list gets the screen.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(listState, state.isSearching) {
        if (state.isSearching) {
            snapshotFlow { listState.isScrollInProgress }.filter { it }.collect { focusManager.clearFocus() }
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.isSearching) {
            speakerResults(state, actions, today)
            return@LazyColumn
        }
        if (state.rows.isEmpty()) item { EmptyState("Noch keine Vorträge in der Liste.") }
        if (!state.groupByFrequency) {
            items(state.rows, key = { it.talk.number }) { row -> TalkRowCard(row, state, actions, today) }
            return@LazyColumn
        }
        state.groups.forEach { group ->
            stickyHeader(key = "group-${group.count}") {
                Text(
                    "${group.title} (${group.rows.size})",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(vertical = 8.dp),
                )
            }
            items(group.rows, key = { it.talk.number }) { row -> TalkRowCard(row, state, actions, today) }
        }
    }
}

private val LIST_LOCK_SIZE = 24.dp

@Composable
private fun TalkRowCard(row: TalkHistoryRow, state: TalkHistoryUiState, actions: TalkHistoryActions, today: LocalDate) {
    SelectableListCard(
        selected = state.selectedNumber == row.talk.number,
        onSelect = { actions.onSelect(row.talk) },
        onDelete = {},
        actionsEnabled = true,
        canDelete = false,
    ) {
        val badge = row.badge(today)
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RecencyStripe(badge.level)
            // The title takes the full width; lock and chip sit at the end of the date line.
            Column(Modifier.weight(1f)) {
                Text("${row.talk.number} – ${row.talk.titleOn(today)}", style = MaterialTheme.typography.titleMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val last = row.entry?.lastHeldOn
                    Text(
                        if (last == null) "noch nie gehalten" else "zuletzt ${last.toDisplayText()}",
                        modifier = Modifier.weight(1f),
                    )
                    if (isInactive(row.talk, today)) {
                        LockBadge(size = LIST_LOCK_SIZE, contentDescription = "gesperrt")
                    }
                    RecencyChip(badge)
                }
            }
        }
    }
}

/** Je gefundenem Redner seine Vorträge mit den Tagen; ein Tipp öffnet den Vortrag. */
private fun LazyListScope.speakerResults(state: TalkHistoryUiState, actions: TalkHistoryActions, today: LocalDate) {
    val results = state.speakerResults
    if (results.isEmpty()) item { Text("Kein Redner gefunden.") }
    results.forEach { speaker ->
        item(key = "speaker-${speaker.speaker}") {
            Text(speaker.speaker, style = MaterialTheme.typography.titleSmall)
        }
        items(speaker.talks, key = { "${speaker.speaker}-${it.talkNumber}" }) { held ->
            SelectableListCard(
                selected = state.selectedNumber == held.talkNumber,
                onSelect = { actions.onSelectNumber(held.talkNumber) },
                onDelete = {},
                actionsEnabled = true,
                canDelete = false,
            ) {
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${held.talkNumber} – ${held.talk?.titleOn(today).orEmpty()}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (isInactive(held.talk, today)) {
                            LockBadge(size = LIST_LOCK_SIZE, contentDescription = "gesperrt")
                        }
                    }
                    Text(held.daysText())
                }
            }
        }
    }
}

/** Zeigt die Tage eines Vortrags; geändert werden sie nur in der Planung am Wochenende. */
@Composable
private fun TalkHistoryDetail(state: TalkHistoryUiState, onCreateRequest: (RequestTarget) -> Unit, today: LocalDate) {
    val row = state.selected
    if (row == null) {
        DetailPlaceholder("Wähle einen Vortrag aus, um zu sehen, wann er gehalten wurde.")
        return
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = nightCardColors()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${row.talk.number} – ${row.talk.titleOn(today)}", style = MaterialTheme.typography.titleMedium)
            blockedReason(row.talk, today)?.let { BlockedNotice(it) }
            val days = row.entry?.heldOn.orEmpty()
            if (days.isEmpty()) Text("Noch nie gehalten.")
            days.reversed().forEach { day ->
                val speaker = row.entry?.speakers?.get(day)
                Text(if (speaker == null) day.toDisplayText() else "${day.toDisplayText()} – $speaker")
            }
            Text("Die Tage ändern sich nur in der Planung am Wochenende.", style = MaterialTheme.typography.bodySmall)
            PotentialSpeakersSection(
                state.potentialSpeakers,
                state.speakerStatus,
                state.canPlan,
                rememberToday(),
                onCreateRequest,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TalkHistoryContentPreview() = PreviewThemeWrapper {
    val talks =
        listOf(
            Talk(1, "Beispielvortrag"),
            Talk(2, "Noch nie gehalten"),
            Talk(3, listOf(TalkVersion("Pausiert", validTo = LocalDate(2000, 1, 1)))),
        )
    TalkHistoryContent(
        state = previewState(
            talks = talks,
            history = listOf(
                TalkHistoryEntry(
                    1,
                    listOf(LocalDate(2026, 3, 1), LocalDate(2026, 10, 25)),
                    speakers = mapOf(LocalDate(2026, 10, 25) to "Muster, Max"),
                ),
            ),
            isLoading = false,
            canView = true,
            selectedNumber = 1,
        ),
        actions = TalkHistoryActions(),
        today = previewToday,
    )
}

@ThemePreviews
@Composable
private fun TalkHistorySearchPreview() = PreviewThemeWrapper {
    val talks = listOf(
        Talk(1, "Beispielvortrag"),
        Talk(2, listOf(TalkVersion("Zweiter Vortrag", validTo = LocalDate(2000, 1, 1)))),
        Talk(3, "Noch nie gehalten"),
    )
    TalkHistoryContent(
        state = previewState(
            talks = talks,
            history = listOf(
                TalkHistoryEntry(
                    1,
                    listOf(LocalDate(2026, 3, 1), LocalDate(2026, 10, 25)),
                    speakers = mapOf(
                        LocalDate(2026, 3, 1) to "Beispiel, Tim (Nord)",
                        LocalDate(2026, 10, 25) to "Muster, Max",
                    ),
                ),
                TalkHistoryEntry(
                    2,
                    listOf(LocalDate(2026, 5, 3)),
                    speakers = mapOf(
                        LocalDate(2026, 5, 3) to "Muster, Max",
                    ),
                ),
            ),
            isLoading = false,
            canView = true,
            query = "mus",
        ),
        actions = TalkHistoryActions(),
        today = previewToday,
    )
}

@ThemePreviews
@Composable
private fun TalkHistoryGroupedPreview() = PreviewThemeWrapper {
    val talks = listOf(Talk(1, "Beispielvortrag"), Talk(2, "Zweiter Vortrag"), Talk(3, "Noch nie gehalten"))
    TalkHistoryContent(
        state = previewState(
            talks = talks,
            history = listOf(TalkHistoryEntry(2, listOf(LocalDate(2026, 5, 3)))),
            isLoading = false,
            canView = true,
            groupByFrequency = true,
        ),
        actions = TalkHistoryActions(),
        today = previewToday,
    )
}
