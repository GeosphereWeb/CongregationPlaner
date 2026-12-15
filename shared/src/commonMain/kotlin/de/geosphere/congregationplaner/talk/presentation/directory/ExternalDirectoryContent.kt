package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.presentation.common.rememberToday
import de.geosphere.congregationplaner.talk.presentation.picker.label
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.AddFab
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.ui.form.EditorBottomBar
import de.geosphere.congregationplaner.ui.list.CollapsingHeaderColumn
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.FormChanges
import de.geosphere.congregationplaner.ui.overlay.rememberFormLeave
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.ListPaneHeader
import kotlinx.datetime.LocalDate

/** Callbacks der Verwaltung; gebündelt, damit die Composables überschaubare Signaturen behalten. */
internal data class ExternalDirectoryActions(
    val onNewCircuit: () -> Unit = {},
    val onNewCongregation: (circuitId: String) -> Unit = {},
    val onNewSpeaker: (congregationId: String) -> Unit = {},
    val onSelectCircuit: (ExternalCircuit) -> Unit = {},
    val onSelectCongregation: (ExternalCongregation) -> Unit = {},
    val onSelectSpeaker: (VisitingSpeaker) -> Unit = {},
    val onEditorChange: (ExternalDirectoryEditor) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onDiscard: () -> Unit = {},
    val onDeleteCircuit: (ExternalCircuit) -> Unit = {},
    val onDeleteCongregation: (ExternalCongregation) -> Unit = {},
    val onDeleteSpeaker: (VisitingSpeaker) -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onToggleCircuit: (String) -> Unit = {},
    val onClearCircuits: () -> Unit = {},
    val onToggleCongregation: (String) -> Unit = {},
    val onClearCongregations: () -> Unit = {},
    val onSearchCongregations: (String) -> Unit = {},
    val onSearchSpeakers: (String) -> Unit = {},
    val onSortByLastVisit: (Boolean) -> Unit = {},
    val onSaveToContacts: () -> Unit = {},
    val onDismissContactsMessage: () -> Unit = {},
)

@Composable
fun ExternalDirectoryScreen(viewModel: ExternalDirectoryViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val isDirty = state.editor?.isDirty == true
    val leave = rememberFormLeave(FormChanges(isDirty, isDirty && !state.isSaving, viewModel.changes::save))
    ExternalDirectoryContent(
        state = state,
        actions = ExternalDirectoryActions(
            onNewCircuit = { leave(viewModel.editor::newCircuit) },
            onNewCongregation = { id -> leave { viewModel.editor.newCongregation(id) } },
            onNewSpeaker = { id -> leave { viewModel.editor.newSpeaker(id) } },
            onSelectCircuit = { circuit -> leave { viewModel.editor.select(circuit) } },
            onSelectCongregation = { congregation -> leave { viewModel.editor.select(congregation) } },
            onSelectSpeaker = { speaker -> leave { viewModel.editor.select(speaker) } },
            onEditorChange = viewModel.editor::update,
            onSave = viewModel.changes::save,
            onSaveToContacts = viewModel.contacts::saveToContacts,
            onDismissContactsMessage = viewModel.contacts::dismissMessage,
            onClose = viewModel.editor::close,
            onDiscard = viewModel.editor::discard,
            onDeleteCircuit = viewModel.changes::delete,
            onDeleteCongregation = viewModel.changes::delete,
            onDeleteSpeaker = viewModel.changes::delete,
            onDismissError = viewModel::dismissError,
            onToggleCircuit = viewModel.filter::toggleCircuit,
            onClearCircuits = viewModel.filter::clearCircuits,
            onToggleCongregation = viewModel.filter::toggleCongregation,
            onClearCongregations = viewModel.filter::clearCongregations,
            onSearchCongregations = viewModel.filter::searchCongregations,
            onSearchSpeakers = viewModel.filter::searchSpeakers,
            onSortByLastVisit = viewModel::setSortByLastVisit,
        ),
        modifier = modifier,
    )
}

/** Filter über der Liste; die Liste ist der Baum oder, nach letztem Besuch sortiert, flach (CP-193). */
@Composable
private fun DirectoryListPane(
    state: ExternalDirectoryUiState,
    actions: ExternalDirectoryActions,
    isBusy: Boolean,
    listState: LazyListState,
    today: LocalDate = rememberToday(),
) {
    CollapsingHeaderColumn(
        listState = listState,
        header = { DirectoryFilterBar(state, actions) },
        // Während der Suche bleibt das Suchfeld sichtbar, auch wenn die Liste gescrollt ist.
        forceVisible = state.speakerQuery.isNotBlank(),
        spacing = 8.dp,
    ) {
        if (state.showsVisitList) {
            SpeakerVisitList(state, actions, isBusy, listState, today)
        } else {
            ExternalDirectoryTree(state, actions, isBusy, listState, today)
        }
    }
}

private fun ExternalDirectoryActions.add(action: AddAction) = when (action.target) {
    AddTarget.CIRCUIT -> onNewCircuit()
    AddTarget.CONGREGATION -> onNewCongregation(action.parentId)
    AddTarget.SPEAKER -> onNewSpeaker(action.parentId)
}

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun ExternalDirectoryContent(
    state: ExternalDirectoryUiState,
    actions: ExternalDirectoryActions,
    modifier: Modifier = Modifier,
) {
    var deleteRequest by remember { mutableStateOf<DeleteRequest?>(null) }
    val isBusy = state.isSaving || state.isDeleting
    val navigator = rememberListDetailNavigation(state, onClose = actions.onClose)
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val listState = rememberLazyListState()

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ListPaneHeader("Externe Redner")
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
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                scaffoldState = navigator.scaffoldState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                listPane = {
                    AnimatedPane { DirectoryListPane(state, actions, isBusy, listState) }
                },
                detailPane = {
                    AnimatedPane {
                        DetailPane(
                            showBack = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] ==
                                PaneAdaptedValue.Hidden,
                            onBack = actions.onClose,
                            backEnabled = !isBusy,
                            title = "Rednerliste",
                            bottomBar = directoryBottomBar(state, actions, isBusy, singlePane),
                        ) {
                            ExternalDirectoryDetail(
                                state = state,
                                actions = actions.copy(
                                    onDiscard = if (singlePane) actions.onClose else actions.onDiscard,
                                ),
                                isBusy = isBusy,
                                onRequestDelete = { deleteRequest = it },
                            )
                        }
                    }
                },
            )
        }
        val addAction = state.addAction
        // On a phone the detail covers the list, so the FAB only stays there for the add action of a saved entry.
        val coveredByDetail = singlePane && state.hasDetail && addAction.target == AddTarget.CIRCUIT
        if (state.canPlan && !coveredByDetail) {
            AddFab(
                onClick = { actions.add(addAction) },
                contentDescription = addAction.target.label,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                enabled = !state.isLoading && !isBusy,
            )
        }
    }

    deleteRequest?.let { request ->
        ConfirmBar(
            title = "Löschen?",
            message = request.text,
            confirmText = "Löschen",
            onConfirm = {
                request.confirm()
                deleteRequest = null
            },
            onDismiss = { deleteRequest = null },
            isDangerous = true,
            enabled = !isBusy,
        )
    }
}

@ThemePreviews
@Composable
private fun ExternalDirectoryContentPreview() = PreviewThemeWrapper {
    ExternalDirectoryContent(state = previewDirectoryState, actions = ExternalDirectoryActions())
}

@ThemePreviews
@Composable
private fun ExternalDirectoryFilteredPreview() = PreviewThemeWrapper {
    val north = ExternalCircuit("c1", "Kreis Nord")
    val south = ExternalCircuit("c2", "Kreis Süd")
    val musterstadt = ExternalCongregation("g1", "c1", "Musterstadt")
    val zell = ExternalCongregation("g2", "c2", "Zell")
    val tim = VisitingSpeaker(id = "s1", congregationId = "g1", lastName = "Beispiel", firstName = "Tim")
    val eva = VisitingSpeaker(id = "s2", congregationId = "g2", lastName = "Muster", firstName = "Eva")
    val directory = ExternalDirectory(listOf(north, south), listOf(musterstadt, zell), listOf(tim, eva))
    Column {
        // Nur die Versammlung gewählt: der Kreis steht auf „Alle“, die Liste zeigt nur Zell.
        ExternalDirectoryContent(
            state = ExternalDirectoryUiState(
                directory = directory,
                filter = DirectoryFilter(congregationIds = setOf("g2")),
                congregationQuery = "ze",
                isLoading = false,
                canView = true,
                canPlan = true,
            ),
            actions = ExternalDirectoryActions(),
        )
    }
}

/** Speichern und Verwerfen unten auf der Detailseite; nur für Planer mit geöffnetem Eintrag. */
private fun directoryBottomBar(
    state: ExternalDirectoryUiState,
    actions: ExternalDirectoryActions,
    isBusy: Boolean,
    singlePane: Boolean,
): (@Composable () -> Unit)? {
    val editor = state.editor?.takeIf { state.canPlan } ?: return null
    return {
        EditorBottomBar(
            isSaving = state.isSaving,
            saveEnabled = !isBusy && editor.isDirty,
            onSave = actions.onSave,
            onDiscard = if (singlePane) actions.onClose else actions.onDiscard,
            discardEnabled = !isBusy,
        )
    }
}
