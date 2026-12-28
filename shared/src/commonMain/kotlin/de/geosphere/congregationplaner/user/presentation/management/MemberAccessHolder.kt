package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_remove_failed
import congregationplaner.shared.generated.resources.member_save_failed
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.usecase.RemoveMemberUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SetMemberApprovalUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SetMemberDemoUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SetMemberRoleUseCase
import de.geosphere.congregationplaner.user.presentation.memberMessage
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** The use cases for a member's access. */
@Inject
class MemberAccessUseCases(
    val setMemberApproval: SetMemberApprovalUseCase,
    val setMemberRole: SetMemberRoleUseCase,
    val removeMember: RemoveMemberUseCase,
    val setMemberDemo: SetMemberDemoUseCase,
)

/** Approval, roles and removal of a member; every change takes effect immediately. */
class MemberAccessHolder(
    private val store: UiStateStore<UserManagementUiState>,
    private val scope: CoroutineScope,
    private val useCases: MemberAccessUseCases,
    private val currentUser: () -> AppUser?,
) {
    fun setApproved(member: AppUser, approved: Boolean) = change(member, Res.string.member_save_failed) {
        useCases.setMemberApproval(it, member, approved).map { saved -> { state -> state.withSavedMember(saved) } }
    }

    fun setDemo(member: AppUser, demo: Boolean) = change(member, Res.string.member_save_failed) {
        useCases.setMemberDemo(it, member, demo).map { saved -> { state -> state.withSavedMember(saved) } }
    }

    fun toggleRole(member: AppUser, role: CongregationRole) = change(member, Res.string.member_save_failed) {
        val members = store.value.members
        useCases.setMemberRole(it, member, role, granted = role !in member.roles, members = members)
            .map { saved -> { state -> state.withSavedMember(saved) } }
    }

    fun remove(member: AppUser) = change(member, Res.string.member_remove_failed) {
        useCases.removeMember(it, member).map {
            { state ->
                state.copy(
                    members = state.members.filterNot { listed -> listed.uid == member.uid },
                    editor = state.editor?.takeUnless { editor -> editor.member?.uid == member.uid },
                    busyMemberIds = state.busyMemberIds - member.uid,
                )
            }
        }
    }

    /**
     * Runs [action] for [member] unless something else is running for them; the result provides the change of the
     * state, an
     * error the message (otherwise [fallback]).
     */
    private fun change(
        member: AppUser,
        fallback: StringResource,
        action: suspend (AppUser) -> Result<(UserManagementUiState) -> UserManagementUiState>,
    ) {
        val user = currentUser()
        if (user == null || member.uid in store.value.busyMemberIds) return
        store.update { it.copy(busyMemberIds = it.busyMemberIds + member.uid, errorMessage = null) }
        scope.launch {
            val result = action(user)
            store.update { state ->
                result.fold(
                    onSuccess = { apply -> apply(state) },
                    onFailure = { exception ->
                        state.copy(
                            busyMemberIds = state.busyMemberIds - member.uid,
                            errorMessage = exception.memberMessage(fallback),
                        )
                    },
                )
            }
        }
    }
}
