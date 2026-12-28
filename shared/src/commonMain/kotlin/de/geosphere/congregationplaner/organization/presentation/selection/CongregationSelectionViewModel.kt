package de.geosphere.congregationplaner.organization.presentation.selection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.select_load_failed
import congregationplaner.shared.generated.resources.select_none_found
import de.geosphere.congregationplaner.congregation.domain.model.CongregationName
import de.geosphere.congregationplaner.congregation.domain.usecase.CreateOwnCongregationUseCase
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.domain.repository.CongregationSelectionStore
import de.geosphere.congregationplaner.organization.domain.usecase.LoadOrganizationUnitsUseCase
import de.geosphere.congregationplaner.organization.presentation.labelRes
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.knownText
import de.geosphere.congregationplaner.presentation.text.rawText
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Selection on one level of the organization structure. */
data class OrgLevelSelection(
    val level: OrgLevel,
    val options: List<OrgUnit> = emptyList(),
    val selectedId: String? = null,
    val isLoading: Boolean = false,
) {
    val selectedUnit: OrgUnit? get() = options.firstOrNull { it.id == selectedId }
}

/** A new congregation the user wants to create: the circuit is fixed, the name is being entered. */
data class NewCongregationDraft(
    val circuitIds: List<String>,
    val circuitName: String,
    val name: String = "",
    val confirmed: Boolean = false,
)

data class CongregationSelectionUiState(
    val selected: SelectedCongregation? = null,
    /** The levels currently being selected; empty while nothing is being chosen. */
    val levels: List<OrgLevelSelection> = emptyList(),
    val inviteLinkInput: String = "",
    val isResolvingLink: Boolean = false,
    val errorMessage: UiText? = null,
    val newCongregation: NewCongregationDraft? = null,
    val isCreating: Boolean = false,
) {
    val isPicking: Boolean get() = levels.isNotEmpty()

    val canApplyInviteLink: Boolean get() = inviteLinkInput.isNotBlank() && !isResolvingLink

    /**
     * The congregation the sign-in runs with: while a new one is noted, the stored selection does not count, else the
     * user
     * would become its member instead of admin of the new one.
     */
    val activeSelection: SelectedCongregation? get() = if (newCongregation != null) null else selected

    /** A new congregation can be created as soon as the circuit is selected. */
    val canStartNewCongregation: Boolean
        get() = levels.getOrNull(OrgLevel.CIRCUIT.ordinal)?.selectedId != null

    /** Circuit and valid name are fixed; creating happens after sign-in. */
    val isNewCongregationReady: Boolean
        get() = newCongregation?.let { CongregationName.validate(it.name) == null } == true

    /** The user confirmed the valid name with "Weiter"; only then does the sign-in follow. */
    val isNewCongregationConfirmed: Boolean
        get() = isNewCongregationReady && newCongregation?.confirmed == true
}

/**
 * Lets the user select their congregation before sign-in: level by level from region to congregation or via an
 * invitation link. The selection is stored locally. New congregation and invitation link are handled by the state
 * holders (ADR-0025).
 */
@Inject
class CongregationSelectionViewModel(
    private val loadUnits: LoadOrganizationUnitsUseCase,
    private val store: CongregationSelectionStore,
    createOwnCongregation: CreateOwnCongregationUseCase,
) : ViewModel() {
    private val uiStore = UiStateStore(CongregationSelectionUiState(selected = store.load()))
    val uiState: StateFlow<CongregationSelectionUiState> = uiStore.state

    private var loadJob: Job? = null

    val newCongregation = NewCongregationHolder(uiStore, viewModelScope, createOwnCongregation, ::select)
    val inviteLink = InviteLinkHolder(uiStore, loadUnits, ::launchLoad, ::select)

    init {
        if (uiStore.value.selected == null) startPicking()
    }

    fun startPicking() {
        uiStore.update {
            it.copy(levels = listOf(OrgLevelSelection(OrgLevel.REGION, isLoading = true)), errorMessage = null)
        }
        loadLevel(OrgLevel.REGION, emptyList())
    }

    /** Cancels the selection; only possible if a congregation is already selected. */
    fun cancelPicking() {
        if (uiStore.value.selected == null) return
        loadJob?.cancel()
        uiStore.update { it.copy(levels = emptyList(), errorMessage = null) }
    }

    fun selectUnit(level: OrgLevel, unitId: String) {
        val levels = uiStore.value.levels
        val current = levels.getOrNull(level.ordinal)?.takeIf { it.level == level } ?: return
        val unit = current.options.firstOrNull { it.id == unitId } ?: return
        // Deeper levels depend on this selection and are discarded.
        val updatedLevels = levels.take(level.ordinal) + current.copy(selectedId = unit.id)
        val ids = updatedLevels.mapNotNull { it.selectedId }
        val child = level.child
        if (child == null) {
            val circuitName = updatedLevels.firstOrNull { it.level == OrgLevel.CIRCUIT }?.selectedUnit?.name.orEmpty()
            CongregationRef.fromIds(ids)?.let { select(SelectedCongregation(it, unit.name, circuitName)) }
        } else {
            uiStore.update {
                it.copy(levels = updatedLevels + OrgLevelSelection(child, isLoading = true), errorMessage = null)
            }
            loadLevel(child, ids)
        }
    }

    /** Reloads the last selected level, e.g. after the network is available again. */
    fun retry() {
        val levels = uiStore.value.levels
        val last = levels.lastOrNull() ?: return startPicking()
        uiStore.update { it.copy(levels = levels.dropLast(1) + last.copy(isLoading = true), errorMessage = null) }
        loadLevel(last.level, levels.dropLast(1).mapNotNull { it.selectedId })
    }

    /** Discards the stored congregation, e.g. to choose another one. */
    fun clearSelection() {
        store.clear()
        uiStore.update { it.copy(selected = null) }
        startPicking()
    }

    private fun select(selection: SelectedCongregation) {
        store.save(selection)
        uiStore.update {
            it.copy(
                selected = selection,
                levels = emptyList(),
                inviteLinkInput = "",
                isResolvingLink = false,
                newCongregation = null,
                isCreating = false,
                errorMessage = null,
            )
        }
    }

    private fun launchLoad(block: suspend () -> Unit) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { block() }
    }

    private fun loadLevel(level: OrgLevel, parentIds: List<String>) = launchLoad {
        val result = loadUnits(level, parentIds)
        uiStore.update { state -> state.withLoadedLevel(level, parentIds, result) }
    }
}

/** Takes over the loading of a level; results of a selection changed in the meantime are discarded. */
internal fun CongregationSelectionUiState.withLoadedLevel(
    level: OrgLevel,
    parentIds: List<String>,
    result: Result<List<OrgUnit>>,
): CongregationSelectionUiState {
    val index = level.ordinal
    val entry = levels.getOrNull(index)
    if (entry?.level != level || levels.take(index).mapNotNull { it.selectedId } != parentIds) return this
    return result.fold(
        onSuccess = { units ->
            copy(
                levels = levels.take(index) + entry.copy(options = units, isLoading = false),
                errorMessage = if (units.isEmpty()) {
                    UiText(Res.string.select_none_found, listOf(UiText(level.labelRes)))
                } else {
                    null
                },
            )
        },
        onFailure = { exception ->
            copy(
                levels = levels.take(index) + entry.copy(isLoading = false),
                errorMessage = exception.knownText() ?: exception.message?.let(::rawText)
                    ?: UiText(Res.string.select_load_failed, listOf(UiText(level.labelRes))),
            )
        },
    )
}
