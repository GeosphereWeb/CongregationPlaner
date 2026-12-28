package de.geosphere.congregationplaner.user.presentation.servicegroup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_own_group_failed
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.FamilyOverview
import de.geosphere.congregationplaner.user.domain.model.familyOverview
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveOwnServiceGroupUseCase
import de.geosphere.congregationplaner.user.presentation.memberMessage
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** [name] is `null` while loading and once the group no longer exists. */
data class OwnServiceGroupUiState(
    val canView: Boolean = false,
    val currentUserId: String? = null,
    val name: String? = null,
    val members: FamilyOverview = FamilyOverview(emptyList(), emptyList()),
    val isLoading: Boolean = true,
    val errorMessage: UiText? = null,
)

/** „Meine Dienstgruppe“: leaders and assistants read the members of their own service group (ADR-0055). */
@Inject
class OwnServiceGroupViewModel(
    private val observeOwnServiceGroup: ObserveOwnServiceGroupUseCase,
    private val policy: UserPermissionPolicy,
) : ViewModel() {
    private val store = UiStateStore(OwnServiceGroupUiState())
    val uiState: StateFlow<OwnServiceGroupUiState> = store.state

    private var observeJob: Job? = null
    private var observed: Any? = null

    fun onCurrentUserChanged(user: AppUser) {
        val canView = policy.canViewOwnServiceGroup(user)
        val source = Triple(user.congregation, user.profile.serviceGroupId, canView)
        if (source == observed) return
        observed = source
        observeJob?.cancel()
        // Starting from an empty state: members of the previous group must not stay visible.
        store.update { OwnServiceGroupUiState(canView = canView, currentUserId = user.uid, isLoading = canView) }
        if (!canView) return
        observeJob = viewModelScope.launch {
            observeOwnServiceGroup(user)
                .catch { exception ->
                    val message = exception.memberMessage(Res.string.member_own_group_failed)
                    // Withdrawn access may arrive here first: nothing stays visible, the next user change loads again.
                    observed = null
                    store.update {
                        OwnServiceGroupUiState(it.canView, it.currentUserId, isLoading = false, errorMessage = message)
                    }
                }.collect { group ->
                    val members = familyOverview(group?.members.orEmpty())
                    store.update { it.copy(name = group?.name, members = members, isLoading = false) }
                }
        }
    }

    fun dismissError() = store.update { it.copy(errorMessage = null) }
}
