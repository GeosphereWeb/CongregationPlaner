package de.geosphere.congregationplaner.organization.presentation.selection

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.select_create_failed
import congregationplaner.shared.generated.resources.select_created_not_chosen
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.congregation.domain.usecase.CreateOwnCongregationUseCase
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.presentation.organizationMessage
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** A new congregation in the selected circuit: enter the name, confirm and create after sign-in (ADR-0018). */
class NewCongregationHolder(
    private val store: UiStateStore<CongregationSelectionUiState>,
    private val scope: CoroutineScope,
    private val createOwnCongregation: CreateOwnCongregationUseCase,
    private val onCreated: (SelectedCongregation) -> Unit,
) {
    /** Starts a new congregation in the selected circuit; the user enters the name afterwards. */
    fun start() {
        val levels = store.value.levels
        val circuit = levels.getOrNull(OrgLevel.CIRCUIT.ordinal)?.takeIf { it.selectedId != null } ?: return
        val circuitIds = levels.take(OrgLevel.CIRCUIT.ordinal + 1).mapNotNull { it.selectedId }
        store.update {
            it.copy(
                newCongregation = NewCongregationDraft(circuitIds, circuit.selectedUnit?.name.orEmpty()),
                errorMessage = null,
            )
        }
    }

    fun changeName(name: String) = store.update { state ->
        state.copy(
            newCongregation = state.newCongregation?.copy(name = createOwnCongregation.limitName(name)),
            errorMessage = null,
        )
    }

    fun confirm() {
        if (!store.value.isNewCongregationReady) return
        store.update { state -> state.copy(newCongregation = state.newCongregation?.copy(confirmed = true)) }
    }

    /** Back to the name input, e.g. to change the noted name. */
    fun edit() = store.update { state -> state.copy(newCongregation = state.newCongregation?.copy(confirmed = false)) }

    fun cancel() = store.update { it.copy(newCongregation = null, isCreating = false, errorMessage = null) }

    /**
     * Creates the noted congregation and selects it; [user] becomes its first admin. This works only after sign-in with
     * a
     * confirmed e-mail address.
     */
    fun create(user: FirebaseUser) {
        val draft = store.value.newCongregation
        if (draft == null || store.value.isCreating) return
        store.update { it.copy(isCreating = true, errorMessage = null) }
        scope.launch {
            createOwnCongregation(draft.circuitIds, draft.name, user)
                .onSuccess { created ->
                    val ref = CongregationRef.fromIds(draft.circuitIds + created.id)
                    if (ref == null) {
                        store.update { it.copy(isCreating = false, errorMessage = CREATED_WITHOUT_PATH_MESSAGE) }
                    } else {
                        onCreated(SelectedCongregation(ref, created.name, draft.circuitName))
                    }
                }.onFailure { exception ->
                    val message = exception.organizationMessage(Res.string.select_create_failed)
                    store.update { it.copy(isCreating = false, errorMessage = message) }
                }
        }
    }

    private companion object {
        val CREATED_WITHOUT_PATH_MESSAGE = UiText(Res.string.select_created_not_chosen)
    }
}
