package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cancel
import congregationplaner.shared.generated.resources.cong_add
import congregationplaner.shared.generated.resources.cong_metadata
import congregationplaner.shared.generated.resources.org_level_congregation
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.AddFab
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.form.EditorBottomBar
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.ListPaneHeader
import org.jetbrains.compose.resources.stringResource

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Suppress("LongMethod")
internal fun CongregationMetadataContent(
    state: CongregationMetadataUiState,
    actions: CongregationMetadataActions,
    modifier: Modifier = Modifier,
) {
    var congregationToDelete by remember { mutableStateOf<CongregationMetadata?>(null) }

    val isBusy = state.isBusy
    val navigator = rememberListDetailNavigation(state, onClose = actions.onCancel)
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val onCancelEditing = if (singlePane) actions.onCancel else actions.onDiscard

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ListPaneHeader(stringResource(Res.string.cong_metadata))

            state.errorMessage?.let { message ->
                Text(message.resolve(), color = MaterialTheme.colorScheme.error)
            }

            if (state.isLoading) {
                LoadingState()
            } else {
                ListDetailPaneScaffold(
                    directive = navigator.scaffoldDirective,
                    scaffoldState = navigator.scaffoldState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    listPane = {
                        AnimatedPane {
                            CongregationListPane(
                                congregations = state.congregations,
                                selectedId = state.editor?.id,
                                modifier = Modifier.fillMaxSize(),
                                onSelect = actions.onSelect,
                                onDelete = { congregationToDelete = it },
                                actionsEnabled = !isBusy,
                                canDelete = state.permissions.canManage,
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
                                title = stringResource(Res.string.org_level_congregation),
                                bottomBar = state.editor?.takeIf { state.permissions.canEditSelection }?.let {
                                    {
                                        EditorBottomBar(
                                            isSaving = state.isSaving,
                                            saveEnabled = !isBusy && state.isEditorDirty,
                                            onSave = actions.onSave,
                                            onDiscard = onCancelEditing,
                                            discardText = stringResource(Res.string.cancel),
                                            discardEnabled = !isBusy,
                                        )
                                    }
                                },
                            ) {
                                CongregationDetail(
                                    congregation = state.editor,
                                    canEdit = state.permissions.canEditSelection,
                                    canEditMeetingTimes = state.permissions.canEditMeetingTimes,
                                    onChange = actions.onUpdate,
                                )
                            }
                        }
                    },
                )
            }
        }
        // On a phone the editor covers the list; the FAB would overlay it there.
        if (state.permissions.canCreate && (!singlePane || state.editor == null)) {
            AddFab(
                onClick = actions.onCreate,
                contentDescription = stringResource(Res.string.cong_add),
                modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding * 2),
                enabled = !state.isLoading && !isBusy,
            )
        }
    }

    congregationToDelete?.let { congregation ->
        DeleteCongregationDialog(
            congregation = congregation,
            isDeleting = state.isDeleting,
            enabled = !state.isBusy,
            onConfirm = {
                actions.onDelete(congregation)
                congregationToDelete = null
            },
            onDismiss = { congregationToDelete = null },
        )
    }
}

@ThemePreviews
@Composable
private fun CongregationMetadataScreenPreview() = PreviewThemeWrapper {
    CongregationMetadataContent(
        state = CongregationMetadataUiState(
            congregations = previewCongregations,
            editor = previewCongregations.first(),
            isLoading = false,
            permissions = CongregationPermissions(
                canCreate = true,
                canManage = true,
                canEditSelection = true,
                canEditMeetingTimes = true,
            ),
        ),
        actions = CongregationMetadataActions(),
    )
}

@Preview(name = "Versammlungsverwaltung (Desktop)", widthDp = 1280, heightDp = 900)
@Composable
private fun CongregationMetadataDesktopPreview() = AppTheme {
    CongregationMetadataContent(
        state = CongregationMetadataUiState(
            congregations = previewCongregations,
            editor = previewCongregations.first(),
            isLoading = false,
            permissions = CongregationPermissions(
                canCreate = true,
                canManage = true,
                canEditSelection = true,
                canEditMeetingTimes = true,
            ),
        ),
        actions = CongregationMetadataActions(),
    )
}
