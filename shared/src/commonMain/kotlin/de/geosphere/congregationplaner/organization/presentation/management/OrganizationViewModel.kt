package de.geosphere.congregationplaner.organization.presentation.management

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.org_delete_failed
import congregationplaner.shared.generated.resources.org_load_failed
import congregationplaner.shared.generated.resources.org_save_failed
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.permission.OrganizationPermissionPolicy
import de.geosphere.congregationplaner.organization.domain.usecase.DeleteOrgUnitUseCase
import de.geosphere.congregationplaner.organization.domain.usecase.LimitOrgUnitInputUseCase
import de.geosphere.congregationplaner.organization.domain.usecase.ObserveOrgUnitsUseCase
import de.geosphere.congregationplaner.organization.domain.usecase.SaveOrgUnitUseCase
import de.geosphere.congregationplaner.organization.presentation.organizationMessage
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.state.followLatest
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** The unit being edited; a new one has no ID yet. */
data class OrgUnitEditorState(val unit: OrgUnit, val original: OrgUnit = unit) {
    val isNew: Boolean get() = original.id.isBlank()
    val isDirty: Boolean get() = unit != original
}

/**
 * The "organization" area: [path] are the expanded units from the region downwards, [units] the entries of the level
 * below. If a circuit is expanded the level is [OrgLevel.CONGREGATION]; the congregations are then shown by the
 * congregation management.
 */
data class OrganizationUiState(
    val path: List<OrgUnit> = emptyList(),
    val units: List<OrgUnit> = emptyList(),
    val editor: OrgUnitEditorState? = null,
    val isLoading: Boolean = true,
    override val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    override val errorMessage: UiText? = null,
    val canManage: Boolean = false,
) : ListDetailState {
    val level: OrgLevel get() = OrgLevel.entries[path.size]
    val parentIds: List<String> get() = path.map(OrgUnit::id)
    override val hasDetail: Boolean get() = editor != null
}

@Inject
class OrganizationViewModel(
    private val observeUnits: ObserveOrgUnitsUseCase,
    private val saveUnit: SaveOrgUnitUseCase,
    private val deleteUnit: DeleteOrgUnitUseCase,
    private val policy: OrganizationPermissionPolicy,
    limitInput: LimitOrgUnitInputUseCase,
) : ViewModel() {
    private val store = UiStateStore(OrganizationUiState())
    val uiState: StateFlow<OrganizationUiState> = store.state

    /** Creating and editing a unit (ADR-0025). */
    val editor = OrgUnitEditorHolder(store, limitInput)

    private var currentUser: AppUser? = null
    private var observeJob: Job? = null

    fun onCurrentUserChanged(user: AppUser) {
        val first = currentUser == null
        currentUser = user
        store.update { it.copy(canManage = policy.canManage(user)) }
        if (first) observe()
    }

    /** Expands [unit] of the current level and shows the level below. */
    fun open(unit: OrgUnit) {
        if (unit.id.isBlank() || !store.value.level.isOrgUnit) return
        navigate(store.value.path + unit)
    }

    /** Jumps back to the level with [depth] expanded units (0 = regions). */
    fun goTo(depth: Int) {
        val path = store.value.path
        if (depth in 0 until path.size) navigate(path.take(depth))
    }

    /** One level up; `false` if the regions are already shown. */
    fun back(): Boolean {
        val depth = store.value.path.size
        if (depth == 0) return false
        goTo(depth - 1)
        return true
    }

    fun save() {
        val state = store.value
        val editor = state.editor ?: return
        val user = currentUser ?: return
        if (state.isSaving || state.isDeleting) return
        store.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            saveUnit(user, state.level, state.parentIds, editor.unit)
                .onSuccess { saved ->
                    store.update {
                        it.copy(
                            units = (it.units.filterNot { unit -> unit.id == saved.id } + saved).sortedForList(),
                            editor = OrgUnitEditorState(saved),
                            isSaving = false,
                        )
                    }
                }.onFailure { error ->
                    store.update {
                        it.copy(isSaving = false, errorMessage = error.organizationMessage(Res.string.org_save_failed))
                    }
                }
        }
    }

    fun delete(unit: OrgUnit) {
        val state = store.value
        val user = currentUser ?: return
        if (state.isSaving || state.isDeleting) return
        store.update { it.copy(isDeleting = true, errorMessage = null) }
        viewModelScope.launch {
            deleteUnit(user, state.level, state.parentIds, unit)
                .onSuccess {
                    store.update {
                        it.copy(
                            units = it.units.filterNot { item -> item.id == unit.id },
                            editor = it.editor?.takeUnless { editor -> editor.original.id == unit.id },
                            isDeleting = false,
                        )
                    }
                }.onFailure { error ->
                    store.update {
                        it.copy(
                            isDeleting = false,
                            errorMessage = error.organizationMessage(Res.string.org_delete_failed),
                        )
                    }
                }
        }
    }

    private fun navigate(path: List<OrgUnit>) {
        store.update { it.copy(path = path, units = emptyList(), editor = null, errorMessage = null) }
        observe()
    }

    private fun observe() {
        observeJob?.cancel()
        val state = store.value
        if (!state.level.isOrgUnit) {
            store.update { it.copy(isLoading = false) }
            return
        }
        store.update { it.copy(isLoading = true) }
        observeJob = viewModelScope.launch {
            observeUnits(state.level, state.parentIds)
                .catch { error ->
                    store.update {
                        it.copy(isLoading = false, errorMessage = error.organizationMessage(Res.string.org_load_failed))
                    }
                }.collect { units ->
                    store.update {
                        it.copy(units = units, isLoading = false, editor = it.editor?.following(units, it.isSaving))
                    }
                }
        }
    }
}

internal fun List<OrgUnit>.sortedForList(): List<OrgUnit> = sortedBy { it.displayName.lowercase() }

/** Follows changes from outside as long as nothing is changed in the editor and nothing is being saved (CP-218). */
internal fun OrgUnitEditorState.following(units: List<OrgUnit>, isSaving: Boolean): OrgUnitEditorState =
    followLatest(original, units.find { it.id == original.id }, isDirty || isSaving)?.let { OrgUnitEditorState(it) }
        ?: this
