package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_error_save
import de.geosphere.congregationplaner.firestore.DemoModeException
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.presentation.schedule.uiText
import de.geosphere.congregationplaner.talk.presentation.schedule.withExternalSpeaker
import de.geosphere.congregationplaner.talk.presentation.schedule.withFreeSpeaker
import de.geosphere.congregationplaner.talk.presentation.schedule.withFreeTalk
import de.geosphere.congregationplaner.talk.presentation.schedule.withSpeaker
import de.geosphere.congregationplaner.talk.presentation.schedule.withTalk
import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** State of the overview that ViewModel and holder share. */
class SpeakerRequestsSession(private val scope: CoroutineScope, val today: LocalDate) {
    internal val state = MutableStateFlow(SpeakerRequestsUiState(today))
    val uiState: StateFlow<SpeakerRequestsUiState> = state.asStateFlow()
    internal var user: AppUser? = null

    /** Opens a dialog; only for planners and not while saving. */
    internal fun openDialog(dialog: RequestDialog) = state.update {
        if (it.canEdit && !it.isSaving) it.copy(dialog = dialog, errorMessage = null) else it
    }

    /**
     * A change: the dialog closes only after success, an error stays visible with the dialog open. [apply] takes the
     * result
     * over into the overview immediately, because on the desktop the new state only arrives with the next query;
     * otherwise
     * quick follow-up changes on the old state would be lost.
     */
    internal fun <T> run(
        action: suspend (AppUser) -> Result<T>,
        apply: (SpeakerRequestsUiState, T) -> SpeakerRequestsUiState,
    ) = run(action, closeDialog = true, apply)

    /** Like [run], but [closeDialog] = false keeps the open page, e.g. after deleting an attempt on it. */
    internal fun <T> run(
        action: suspend (AppUser) -> Result<T>,
        closeDialog: Boolean,
        apply: (SpeakerRequestsUiState, T) -> SpeakerRequestsUiState,
    ) {
        val user = user ?: return
        if (state.value.isSaving || !state.value.canEdit) return
        state.update { it.copy(isSaving = true, errorMessage = null) }
        scope.launch {
            action(user)
                .onSuccess { result ->
                    state.update { current ->
                        val applied = apply(current, result)
                        applied.copy(isSaving = false, dialog = if (closeDialog) null else applied.dialog)
                    }
                }
                .onFailure { error -> state.update { it.copy(isSaving = false, errorMessage = messageOf(error)) } }
        }
    }
}

/** Contact form: open, change and save it as a contact attempt. */
class RequestContactHolder(
    private val session: SpeakerRequestsSession,
    private val useCases: SpeakerRequestChangeUseCases,
    private val stepUseCases: RequestStepUseCases,
) {
    /** Deletes an attempt entered by mistake; the page asks first and keeps the form open. */
    fun deleteAttempt(attempt: ContactAttempt) {
        val dialog = session.state.value.dialog as? RequestDialog.Contact ?: return
        session.run({ user -> stepUseCases.deleteAttempt(user, dialog.request, attempt) }, closeDialog = false) {
                state,
                updated,
            ->
            val contact = state.dialog as? RequestDialog.Contact
            state.withRequest(updated).copy(dialog = contact?.copy(request = updated) ?: state.dialog)
        }
    }

    fun openContact(open: OpenRequest) {
        contactLaunched(open, ContactKind.CALL)
    }

    /** After a call, WhatsApp or e-mail from the contact menu: open the form with that kind. */
    fun contactLaunched(open: OpenRequest, kind: ContactKind) {
        // A request set aside has no follow-up highlight: losing its reminder would lose the speaker.
        val remindOn = open.request.remindOn?.takeIf { open.isDeferred && it > session.today }
        session.openDialog(RequestDialog.Contact(open.request, ContactForm.opened(kind, session.today, remindOn)))
    }

    fun updateContactForm(form: ContactForm) = session.state.update { state ->
        val dialog = state.dialog as? RequestDialog.Contact ?: return@update state
        state.copy(dialog = dialog.copy(form = form.copy(note = limitAttemptNote(form.note))))
    }

    fun saveContact() {
        val dialog = session.state.value.dialog as? RequestDialog.Contact ?: return
        val form = dialog.form
        val result = form.result ?: return
        val attempt = ContactAttempt(form.date, form.kind, result, form.note)
        session.run(
            { user -> useCases.addContact(user, dialog.request, attempt, form.remindOn) },
            SpeakerRequestsUiState::withRequest,
        )
    }
}

/** Accept, decline and assign a day for existing requests. */
class RequestChangesHolder(
    private val session: SpeakerRequestsSession,
    private val useCases: SpeakerRequestChangeUseCases,
) {
    /** Accepted: the request leaves the list and undo stays offered. */
    fun accept(open: OpenRequest) = session.run({ user -> useCases.accept(user, open) }) { state, _ ->
        state.withoutRequest(open.request.id).copy(undo = RequestUndo.Accepted(open))
    }

    fun askDecline(open: OpenRequest) = session.openDialog(RequestDialog.Decline(open))

    fun confirmDecline() {
        val dialog = session.state.value.dialog as? RequestDialog.Decline ?: return
        session.run({ user -> useCases.decline(user, dialog.open) }) { state, _ ->
            state.withoutRequest(dialog.open.request.id)
        }
    }

    fun openAssign(open: OpenRequest) = session.openDialog(RequestDialog.Assign(open.request))

    fun assign(slot: TalkSlot) {
        val dialog = session.state.value.dialog as? RequestDialog.Assign ?: return
        session.run({ user ->
            useCases.assign(user, dialog.request, slot, session.state.value.absences)
        }) { state, assigned ->
            // Undo writes the old request back and would set it aside again.
            state.withAssigned(assigned).copy(undo = null)
        }
    }
}

/** New request without day: speaker and talk are chosen as in the slot. */
class RequestDraftHolder(
    private val session: SpeakerRequestsSession,
    private val save: SaveSpeakerRequestUseCase,
    private val onOpen: () -> Unit,
) {
    /** Opens the dialog; [onOpen] loads speakers and talks only now. */
    fun newRequest() {
        session.openDialog(RequestDialog.New(TalkSlot(session.today, LocalTime(0, 0))))
        onOpen()
    }

    /** Opens the dialog with a prepared draft (speaker and talk already chosen). */
    fun newRequestWith(draft: TalkSlot) {
        session.openDialog(RequestDialog.New(draft))
        onOpen()
    }

    fun selectSpeaker(speaker: MemberRef?) = update { it.withSpeaker(speaker) ?: it }

    fun selectExternalSpeaker(speaker: ExternalSpeaker?) = update { it.withExternalSpeaker(speaker) }

    fun selectFreeSpeaker(name: String) = update { it.withFreeSpeaker(name) }

    fun selectTalk(talk: Talk?) = update { it.withTalk(talk) }

    fun selectFreeTalk(title: String) = update { it.withFreeTalk(title) }

    fun updateNote(note: String) = session.state.update { state ->
        val dialog = state.dialog as? RequestDialog.New ?: return@update state
        state.copy(dialog = dialog.copy(note = note.take(SpeakerRequest.MAX_NOTE_LENGTH)))
    }

    fun saveNew() {
        val dialog = session.state.value.dialog as? RequestDialog.New ?: return
        val request = requestFromDraft(dialog.draft, dialog.note, session.today)
        session.run({ user -> save(user, request, session.today) }, SpeakerRequestsUiState::withNewRequest)
    }

    private fun update(change: (TalkSlot) -> TalkSlot) = session.state.update { state ->
        val dialog = state.dialog as? RequestDialog.New ?: return@update state
        state.copy(dialog = dialog.copy(draft = change(dialog.draft)))
    }
}

internal fun SpeakerRequestsUiState.withRequest(request: SpeakerRequest): SpeakerRequestsUiState =
    copy(items = items.map { if (it.request.id == request.id) it.copy(request = request) else it })

internal fun SpeakerRequestsUiState.withoutRequest(id: String): SpeakerRequestsUiState =
    copy(items = items.filterNot { it.request.id == id })

/** The Firestore listener may have delivered the new request before saving finished (Android). */
internal fun SpeakerRequestsUiState.withNewRequest(request: SpeakerRequest): SpeakerRequestsUiState =
    if (items.any { it.request.id == request.id }) {
        this
    } else {
        copy(items = items + OpenRequest(request, slot = null, needsFollowUp = false, datePassed = false))
    }

/** The request now lies on [slot]: speaker and talk are on the slot, the day is taken. */
internal fun SpeakerRequestsUiState.withAssigned(slot: TalkSlot): SpeakerRequestsUiState = copy(
    items = items.map { open ->
        if (open.request.id != slot.requestId) {
            open
        } else {
            open.copy(request = open.request.dated(), slot = slot)
        }
    },
    allSlots = allSlots.filterNot { it.date == slot.date } + slot,
)

internal fun messageOf(error: Throwable): UiText = when (error) {
    is TalkScheduleException -> error.uiText()
    is DemoModeException -> error.messageOr(Res.string.request_error_save)
    else -> UiText(Res.string.request_error_save)
}
