package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

/** Sets requests aside for later and takes them back (CP-303). */
class RequestDeferHolder(private val session: SpeakerRequestsSession, private val useCases: RequestDeferUseCases) {
    /** Opens the page with the note of the request; a reminder that is already due is not taken over. */
    fun askDefer(open: OpenRequest) = session.openDialog(
        RequestDialog.Defer(
            open,
            open.request.note.orEmpty(),
            open.request.remindOn?.takeIf { it > session.today },
        ),
    )

    fun updateNote(note: String) = update { it.copy(note = note.take(SpeakerRequest.MAX_NOTE_LENGTH)) }

    /** Only a day after today is taken over, so that the page does not show a reminder that would not be saved. */
    fun updateReminder(remindOn: LocalDate?) =
        update { it.copy(remindOn = remindOn?.takeIf { day -> day > session.today }) }

    fun confirmDefer() {
        val dialog = session.state.value.dialog as? RequestDialog.Defer ?: return
        session.run({ user ->
            useCases.defer(user, dialog.open, dialog.remindOn, dialog.note, session.today)
        }) { state, deferred ->
            // Undo of an earlier change would give the request its day again.
            state.withDeferred(dialog.open, deferred).copy(undo = null)
        }
    }

    fun resume(open: OpenRequest) = session.run({ user -> useCases.resume(user, open.request) }) { state, resumed ->
        state.withRequest(resumed).copy(
            // Undo writes the old request back and would set it aside again.
            undo = null,
            items = state.items.map {
                if (it.request.id == resumed.id) it.copy(request = resumed, reminderDue = false) else it
            },
        )
    }

    private fun update(change: (RequestDialog.Defer) -> RequestDialog.Defer) = session.state.update { state ->
        val dialog = state.dialog as? RequestDialog.Defer ?: return@update state
        state.copy(dialog = change(dialog))
    }
}

/** A request set aside has no day and nothing to follow up. */
internal fun SpeakerRequestsUiState.withDeferred(open: OpenRequest, deferred: SpeakerRequest): SpeakerRequestsUiState {
    val released = withReleased(open, deferred)
    return released.copy(
        items = released.items.map {
            if (it.request.id == deferred.id) it.copy(needsFollowUp = false, reminderDue = false) else it
        },
    )
}
