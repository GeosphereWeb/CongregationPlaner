package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import de.geosphere.congregationplaner.ui.overlay.FormChanges
import de.geosphere.congregationplaner.ui.overlay.rememberFormLeave

@Composable
fun CongregationMetadataScreen(viewModel: CongregationMetadataViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val leave = rememberFormLeave(
        FormChanges(state.isEditorDirty, state.isEditorDirty && !state.isBusy, viewModel::saveCongregation),
    )

    CongregationMetadataContent(
        state = state,
        modifier = modifier,
        actions = CongregationMetadataActions(
            onCreate = { leave(viewModel::createCongregation) },
            onSelect = { congregation -> leave { viewModel.editCongregation(congregation) } },
            onUpdate = viewModel::updateEditor,
            onSave = viewModel::saveCongregation,
            onCancel = viewModel::cancelEditing,
            onDiscard = viewModel::discardChanges,
            onDelete = viewModel::deleteCongregation,
        ),
    )
}
