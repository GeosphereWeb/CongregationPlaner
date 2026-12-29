package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.canRevert
import de.geosphere.congregationplaner.talk.domain.usecase.withoutAssignment
import kotlinx.coroutines.flow.update

/** Takes done steps back after asking, and undoes the last change while the snackbar offers it. */
class RequestStepHolder(
    private val session: SpeakerRequestsSession,
    private val changes: SpeakerRequestChangeUseCases,
    private val useCases: RequestStepUseCases,
) {
    fun askRevert(open: OpenRequest, step: RequestStep) {
        if (open.canRevert(step)) session.openDialog(RequestDialog.RevertStep(open, step))
    }

    fun confirmRevert() {
        val dialog = session.state.value.dialog as? RequestDialog.RevertStep ?: return
        val open = dialog.open
        when (dialog.step) {
            RequestStep.CONTACTED -> session.run({ user ->
                useCases.revertContacted(user, open.request)
            }) { state, reverted ->
                state.withRequest(reverted).copy(undo = RequestUndo.ContactReverted(open))
            }
            RequestStep.DATE_ASSIGNED -> session.run({ user -> useCases.releaseDate(user, open) }) { state, released ->
                state.withReleased(open, released).copy(undo = RequestUndo.DateReleased(open, released))
            }
            RequestStep.CONFIRMED -> Unit
        }
    }

    fun undo() {
        val undo = session.state.value.undo ?: return
        session.state.update { it.copy(undo = null) }
        when (undo) {
            is RequestUndo.Accepted -> undoAccept(undo.open)
            is RequestUndo.ContactReverted -> session.run({ user ->
                useCases.restore(user, undo.open.request)
            }) { state, _ ->
                state.withRequest(undo.open.request)
            }
            is RequestUndo.DateReleased -> {
                val current = session.state.value.allSlots.firstOrNull { it.date == undo.open.slot?.date } ?: return
                session.run(
                    { user -> changes.assign(user, undo.released, current, emptyList()) },
                    SpeakerRequestsUiState::withAssigned,
                )
            }
        }
    }

    fun dismissUndo() = session.state.update { it.copy(undo = null) }

    private fun undoAccept(accepted: OpenRequest) {
        // On desktop the slot may still show the old reference; another request's reference stays and makes undo fail.
        val current = session.state.value.allSlots.firstOrNull { it.date == accepted.slot?.date }
            ?.let { if (it.requestId == accepted.request.id) it.copy(requestId = null) else it }
        session.run({ user -> useCases.undoAccept(user, accepted, current) }) { state, _ ->
            state.copy(items = state.items.filterNot { it.request.id == accepted.request.id } + accepted)
        }
    }
}

/** The day of [open] is free again: the request has no day, and the slot no longer carries it. */
internal fun SpeakerRequestsUiState.withReleased(
    open: OpenRequest,
    released: de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest,
): SpeakerRequestsUiState = copy(
    items = items.map { if (it.request.id == open.request.id) it.copy(request = released, slot = null) else it },
    allSlots = allSlots.map { if (it.date == open.slot?.date) it.withoutAssignment() else it },
)
