package de.geosphere.congregationplaner.organization.presentation.management

import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.usecase.LimitOrgUnitInputUseCase
import de.geosphere.congregationplaner.presentation.state.UiStateStore

/** Opens, changes and closes the editor of an organization unit. */
class OrgUnitEditorHolder(
    private val store: UiStateStore<OrganizationUiState>,
    private val limitInput: LimitOrgUnitInputUseCase,
) {
    fun create() {
        if (store.value.canManage) store.update { it.copy(editor = OrgUnitEditorState(OrgUnit()), errorMessage = null) }
    }

    fun edit(unit: OrgUnit) = store.update { it.copy(editor = OrgUnitEditorState(unit), errorMessage = null) }

    /** The ID is a path segment and stays unchanged; the names are cut to the allowed length. */
    fun update(unit: OrgUnit) = store.update { state ->
        val editor = state.editor ?: return@update state
        state.copy(editor = editor.copy(unit = limitInput(unit, editor.original)))
    }

    fun cancel() = store.update { it.copy(editor = null, errorMessage = null) }

    /** Discards changes but keeps the selected unit open; a new one is closed. */
    fun discard() = store.update { state ->
        state.copy(
            editor = state.editor?.takeUnless {
                it.isNew
            }?.let { it.copy(unit = it.original) },
            errorMessage = null,
        )
    }
}
