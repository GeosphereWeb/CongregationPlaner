package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_not_reassigned
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.hasAssignment
import de.geosphere.congregationplaner.talk.domain.usecase.ReassignTalkUseCase
import kotlinx.coroutines.launch

/**
 * Moves the talk of the opened slot to another day: [start] closes the editor so that the list is visible; the next
 * tapped slot is the target day. If it is occupied, [ReassignState.swapTarget] asks first.
 */
class ReassignHolder(private val session: TalkScheduleSession, private val reassignTalk: ReassignTalkUseCase) {
    private val store get() = session.store

    fun start() {
        val state = store.value
        val source = state.editor?.original?.takeIf { state.canStartReassign } ?: return
        if (session.allowedUser() == null) return
        store.update { it.copy(reassign = ReassignState(source), editor = null, errorMessage = null) }
    }

    fun cancel() = store.update { it.copy(reassign = null) }

    /** The tapped slot as target day; the same day cancels. */
    fun pickTarget(target: TalkSlot) {
        val reassign = store.value.reassign ?: return
        when {
            store.value.isSaving -> Unit
            target.date == reassign.source.date -> cancel()
            target.hasAssignment -> store.update { it.copy(reassign = reassign.copy(swapTarget = target)) }
            else -> perform(reassign.source, target)
        }
    }

    fun confirmSwap() {
        val reassign = store.value.reassign ?: return
        reassign.swapTarget?.let { perform(reassign.source, it) }
    }

    fun dismissSwap() = store.update { it.copy(reassign = it.reassign?.copy(swapTarget = null)) }

    private fun perform(from: TalkSlot, to: TalkSlot) {
        val user = session.allowedUser() ?: return
        store.update { it.copy(isSaving = true, errorMessage = null) }
        session.scope.launch {
            reassignTalk(user, from, to, store.value.absences)
                .onSuccess { (newFrom, newTo) ->
                    store.update {
                        it.copy(isSaving = false, reassign = null, infoMessage = reassignedMessage(newFrom, newTo))
                    }
                }.onFailure {
                    session.fail(it, Res.string.planning_not_reassigned)
                    dismissSwap()
                }
        }
    }
}
