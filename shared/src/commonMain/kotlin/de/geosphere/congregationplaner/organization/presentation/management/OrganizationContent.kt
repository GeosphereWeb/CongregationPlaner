package de.geosphere.congregationplaner.organization.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cancel
import congregationplaner.shared.generated.resources.name
import congregationplaner.shared.generated.resources.org_add
import congregationplaner.shared.generated.resources.org_create
import congregationplaner.shared.generated.resources.org_delete_text
import congregationplaner.shared.generated.resources.org_delete_title
import congregationplaner.shared.generated.resources.org_edit
import congregationplaner.shared.generated.resources.org_none_yet
import congregationplaner.shared.generated.resources.org_open_hint
import congregationplaner.shared.generated.resources.org_overseer_optional
import congregationplaner.shared.generated.resources.org_overseer_value
import congregationplaner.shared.generated.resources.planning_delete
import de.geosphere.congregationplaner.congregation.presentation.CongregationMetadataRoute
import de.geosphere.congregationplaner.organization.di.OrganizationManagementGraph
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.presentation.labelRes
import de.geosphere.congregationplaner.organization.presentation.pluralRes
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.button.AddFab
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.form.EditorBottomBar
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.rememberFormLeave
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OrganizationRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<OrganizationManagementGraph>().organizationViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    val state by viewModel.uiState.collectAsState()
    // One level up as long as no entry is open; the list view closes the detail itself.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.path.isNotEmpty() && state.editor == null,
        onBackCompleted = { viewModel.back() },
    )
    val editor = state.editor
    val leave = rememberFormLeave(editor?.isDirty == true)
    Column(Modifier.fillMaxSize()) {
        // The title "Organisation" is already shown by the area header; here is only the path.
        // TextButton brings 12 dp inner padding; 4 + 12 gives the same 16 dp edge as the content below.
        Column(Modifier.padding(start = 4.dp, top = 8.dp, end = 16.dp)) {
            PathBar(state.path, onGoTo = { depth -> leave { viewModel.goTo(depth) } })
        }
        if (state.level == OrgLevel.CONGREGATION) {
            CongregationMetadataRoute(currentUser, circuitIds = state.parentIds)
        } else {
            OrganizationContent(
                state = state,
                actions = OrganizationActions(
                    onCreate = { leave(viewModel.editor::create) },
                    onSelect = { unit -> leave { viewModel.editor.edit(unit) } },
                    onOpen = { unit -> leave { viewModel.open(unit) } },
                    onUpdate = viewModel.editor::update,
                    onSave = viewModel::save,
                    onCancel = viewModel.editor::cancel,
                    onDiscard = viewModel.editor::discard,
                    onDelete = viewModel::delete,
                ),
            )
        }
    }
}

/** Actions of the area; bundled so that the composables keep manageable signatures. */
internal data class OrganizationActions(
    val onCreate: () -> Unit = {},
    val onSelect: (OrgUnit) -> Unit = {},
    val onOpen: (OrgUnit) -> Unit = {},
    val onUpdate: (OrgUnit) -> Unit = {},
    val onSave: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onDiscard: () -> Unit = {},
    val onDelete: (OrgUnit) -> Unit = {},
)

/** "Regionen › EMEA › Europa": every entry except the last jumps back to its level. */
@Composable
private fun PathBar(path: List<OrgUnit>, onGoTo: (Int) -> Unit) {
    val labels = listOf(stringResource(OrgLevel.REGION.pluralRes)) + path.map(OrgUnit::displayName)
    FlowRow(verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { depth, label ->
            if (depth > 0) Text("›", color = NightColors.OnBackgroundMuted)
            val isCurrent = depth == labels.lastIndex
            TextButton(onClick = { onGoTo(depth) }, enabled = !isCurrent) {
                Text(label, color = if (isCurrent) NightColors.OnBackground else NightColors.Lavender)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Suppress("LongMethod")
internal fun OrganizationContent(
    state: OrganizationUiState,
    actions: OrganizationActions,
    modifier: Modifier = Modifier,
) {
    var unitToDelete by remember { mutableStateOf<OrgUnit?>(null) }
    val isBusy = state.isSaving || state.isDeleting
    val navigator = rememberListDetailNavigation(state, onClose = actions.onCancel)
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val onCancelEditing = if (singlePane) actions.onCancel else actions.onDiscard
    val level = state.level

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.errorMessage?.let { Text(it.resolve(), color = MaterialTheme.colorScheme.error) }

            if (state.isLoading) {
                LoadingState()
            } else {
                ListDetailPaneScaffold(
                    directive = navigator.scaffoldDirective,
                    scaffoldState = navigator.scaffoldState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    listPane = {
                        AnimatedPane {
                            OrgUnitList(
                                level = level,
                                units = state.units,
                                selectedId = state.editor?.original?.id,
                                actionsEnabled = !isBusy,
                                canManage = state.canManage,
                                onOpen = actions.onOpen,
                                onEdit = actions.onSelect,
                                onDelete = { unitToDelete = it },
                            )
                        }
                    },
                    detailPane = {
                        AnimatedPane {
                            DetailPane(
                                showBack = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] ==
                                    PaneAdaptedValue.Hidden,
                                onBack = actions.onCancel,
                                backEnabled = !isBusy,
                                title = stringResource(level.labelRes),
                                bottomBar = state.editor?.let { editor ->
                                    {
                                        EditorBottomBar(
                                            isSaving = state.isSaving,
                                            saveEnabled = !isBusy && editor.isDirty,
                                            onSave = actions.onSave,
                                            onDiscard = onCancelEditing,
                                            discardText = stringResource(Res.string.cancel),
                                            discardEnabled = !isBusy,
                                        )
                                    }
                                },
                            ) {
                                val editor = state.editor
                                if (editor == null) {
                                    DetailPlaceholder(stringResource(Res.string.org_open_hint))
                                } else {
                                    OrgUnitEditor(
                                        level = level,
                                        editor = editor,
                                        isBusy = isBusy,
                                        actions = actions.copy(onCancel = onCancelEditing),
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
        // On the phone the editor covers the list; there the FAB would overlay it.
        if (state.canManage && (!singlePane || state.editor == null)) {
            AddFab(
                onClick = actions.onCreate,
                contentDescription = stringResource(Res.string.org_add, stringResource(level.labelRes)),
                modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding * 2),
                enabled = !state.isLoading && !isBusy,
            )
        }
    }

    unitToDelete?.let { unit ->
        ConfirmBar(
            title = stringResource(Res.string.org_delete_title, stringResource(level.labelRes)),
            message = stringResource(
                Res.string.org_delete_text,
                unit.displayName,
                stringResource(checkNotNull(level.child).pluralRes),
            ),
            confirmText = stringResource(Res.string.planning_delete),
            onConfirm = {
                actions.onDelete(unit)
                unitToDelete = null
            },
            onDismiss = { unitToDelete = null },
            isDangerous = true,
            enabled = !isBusy,
        )
    }
}

@Composable
@Suppress("LongParameterList")
private fun OrgUnitList(
    level: OrgLevel,
    units: List<OrgUnit>,
    selectedId: String?,
    actionsEnabled: Boolean,
    canManage: Boolean,
    onOpen: (OrgUnit) -> Unit,
    onEdit: (OrgUnit) -> Unit,
    onDelete: (OrgUnit) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = FabClearance),
    ) {
        item { Text(stringResource(level.pluralRes), style = MaterialTheme.typography.titleMedium) }
        if (units.isEmpty()) {
            item { EmptyState(stringResource(Res.string.org_none_yet, stringResource(level.pluralRes))) }
        }
        // A tap opens the level below; editing is done via its own action.
        items(units, key = { it.id }) { unit ->
            SelectableListCard(
                selected = unit.id == selectedId,
                onSelect = { onOpen(unit) },
                onDelete = { onDelete(unit) },
                actionsEnabled = actionsEnabled,
                canDelete = canManage,
                onEdit = { onEdit(unit) }.takeIf { canManage },
            ) {
                Text("${unit.displayName}  ›", style = MaterialTheme.typography.titleMedium)
                if (unit.overseerName.isNotBlank()) {
                    Text(
                        stringResource(Res.string.org_overseer_value, unit.overseerName),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun OrgUnitEditor(level: OrgLevel, editor: OrgUnitEditorState, isBusy: Boolean, actions: OrganizationActions) {
    val unit = editor.unit
    Card(colors = nightCardColors()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(
                    if (editor.isNew) Res.string.org_create else Res.string.org_edit,
                    stringResource(level.labelRes),
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = unit.name,
                onValueChange = { actions.onUpdate(unit.copy(name = it)) },
                label = { Text(stringResource(Res.string.name)) },
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            )
            if (level == OrgLevel.CIRCUIT) {
                OutlinedTextField(
                    value = unit.overseerName,
                    onValueChange = { actions.onUpdate(unit.copy(overseerName = it)) },
                    label = { Text(stringResource(Res.string.org_overseer_optional)) },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun OrganizationContentPreview() = PreviewThemeWrapper {
    val circuits = listOf(OrgUnit("c1", "Kreis Nord", "Max Muster"), OrgUnit("c2", "Kreis Süd"))
    OrganizationContent(
        state = OrganizationUiState(
            path = listOf(OrgUnit("r", "EMEA"), OrgUnit("s", "Europa"), OrgUnit("b", "Mitteleuropa")),
            units = circuits,
            editor = OrgUnitEditorState(circuits.first()),
            isLoading = false,
            canManage = true,
        ),
        actions = OrganizationActions(),
    )
}
