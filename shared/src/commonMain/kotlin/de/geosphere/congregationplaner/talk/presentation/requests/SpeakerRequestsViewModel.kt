package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.assignableSlots
import de.geosphere.congregationplaner.talk.domain.model.filterCounts
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.AcceptSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.AddContactAttemptUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.AssignRequestToDateUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeclineSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteContactAttemptUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveOpenRequestsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ReleaseRequestDateUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.RestoreSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.RevertContactedUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.UndoAcceptSpeakerRequestUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Der offene Dialog der Übersicht; `null` im Zustand heißt: keiner. */
sealed interface RequestDialog {
    /** Contact form; [request] gives the history, [form] the inputs. */
    data class Contact(val request: SpeakerRequest, val form: ContactForm) : RequestDialog

    data class Assign(val request: SpeakerRequest) : RequestDialog

    data class Decline(val open: OpenRequest) : RequestDialog

    /** Asks before taking a done [step] of [open] back. */
    data class RevertStep(val open: OpenRequest, val step: RequestStep) : RequestDialog

    /**
     * Neue Anfrage ohne Tag; Redner und Vortrag stehen im [draft], damit die Auswahl wie im Termin funktioniert.
     * [opened] ist der Entwurf beim Öffnen; `copy` behält ihn.
     */
    data class New(val draft: TalkSlot, val note: String = "", val opened: TalkSlot = draft) : RequestDialog {
        val isDirty: Boolean get() = draft != opened || note.isNotEmpty()
    }
}

/** The last change that the snackbar still offers to undo; each keeps what undo needs. */
sealed interface RequestUndo {
    data class Accepted(val open: OpenRequest) : RequestUndo

    /** [open] as it was before CONTACTED was taken back. */
    data class ContactReverted(val open: OpenRequest) : RequestUndo

    /** [open] as it was before the day was released; [released] is the request without a day. */
    data class DateReleased(val open: OpenRequest, val released: SpeakerRequest) : RequestUndo
}

data class SpeakerRequestsUiState(
    val today: LocalDate,
    val items: List<OpenRequest> = emptyList(),
    val canEdit: Boolean = false,
    val isLoading: Boolean = true,
    val allSlots: List<TalkSlot> = emptyList(),
    val speakers: List<Speaker> = emptyList(),
    val externalSpeakers: List<ExternalSpeaker> = emptyList(),
    val talks: List<Talk> = emptyList(),
    val dialog: RequestDialog? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val filter: RequestFilter = RequestFilter.ALL,
    /** The last change while undo is offered. */
    val undo: RequestUndo? = null,
    /** The request a jump from the schedule points at; highlighted for a few seconds. */
    val focusedRequestId: String? = null,
) {
    /** Position of the focused card in the list (the error banner above counts); `null` while it is not shown. */
    val focusedIndex: Int?
        get() {
            val index = visibleItems.indexOfFirst { it.request.id == focusedRequestId }
            if (focusedRequestId == null || index < 0) return null
            return index + if (showsErrorBanner) 1 else 0
        }

    /** The error shows above the list, not on an open dialog. */
    val showsErrorBanner: Boolean get() = errorMessage != null && dialog == null

    val assignableSlots: List<TalkSlot> get() = assignableSlots(allSlots, today)

    val visibleItems: List<OpenRequest> get() = items.filter(filter::matches)

    val counts: Map<RequestFilter, Int> get() = filterCounts(items)

    /** The request whose contact form is open, for name and congregation on the page. */
    val contactSubject: OpenRequest?
        get() = (dialog as? RequestDialog.Contact)?.let { contact ->
            items.firstOrNull {
                it.request.id ==
                    contact.request.id
            }
        }
}

/** Die UseCases, die eine Anfrage ändern. */
@Inject
class SpeakerRequestChangeUseCases(
    val save: SaveSpeakerRequestUseCase,
    val addContact: AddContactAttemptUseCase,
    val accept: AcceptSpeakerRequestUseCase,
    val decline: DeclineSpeakerRequestUseCase,
    val assign: AssignRequestToDateUseCase,
)

/** The use cases that take a step back or undo the last change. */
@Inject
class RequestStepUseCases(
    val undoAccept: UndoAcceptSpeakerRequestUseCase,
    val revertContacted: RevertContactedUseCase,
    val restore: RestoreSpeakerRequestUseCase,
    val releaseDate: ReleaseRequestDateUseCase,
    val deleteAttempt: DeleteContactAttemptUseCase,
)

/** Redner und Vorträge für den Dialog „Anfrage ohne Tag“. */
@Inject
class RequestReferenceUseCases(
    val members: ObserveTalkMembersUseCase,
    val externals: ObserveExternalSpeakersUseCase,
    val catalog: ObserveCongregationTalksUseCase,
)

/**
 * Übersicht der offenen Redneranfragen (ADR-0039): Planer ändern sie, Helfer sehen sie nur. Die Änderungen liegen in
 * [changes] (bestehende Anfragen) und [draft] (neue Anfrage ohne Tag).
 */
@Inject
class SpeakerRequestsViewModel(
    private val observeOpen: ObserveOpenRequestsUseCase,
    changeUseCases: SpeakerRequestChangeUseCases,
    stepUseCases: RequestStepUseCases,
    private val reference: RequestReferenceUseCases,
    private val policy: TalkSchedulePermissionPolicy,
) : ViewModel() {
    private val session = SpeakerRequestsSession(viewModelScope, Clock.System.todayIn(TimeZone.currentSystemDefault()))
    val uiState = session.uiState

    val changes = RequestChangesHolder(session, changeUseCases)
    val contact = RequestContactHolder(session, changeUseCases, stepUseCases)
    val steps = RequestStepHolder(session, changeUseCases, stepUseCases)
    val draft = RequestDraftHolder(session, changeUseCases.save) { loadReference() }

    private var observeJob: Job? = null
    private var focusJob: Job? = null
    private var referenceJob: Job? = null
    private var referenceLoaded = false

    /** Redner und Vortrag aus der Vortragshistorie; der Dialog öffnet sich, sobald Redner und Vorträge geladen sind. */
    private var pendingTarget: RequestTarget? = null

    fun onCurrentUserChanged(user: AppUser) {
        if (user == session.user) return
        session.user = user
        val canEdit = policy.canPlanTalks(user)
        val today = session.today
        // A jump that arrived before the user keeps its highlight.
        val focused = session.state.value.focusedRequestId
        session.state.value = SpeakerRequestsUiState(today, canEdit = canEdit, focusedRequestId = focused)
        observeJob?.cancel()
        referenceJob?.cancel()
        referenceLoaded = false
        observeJob = viewModelScope.launch {
            observeOpen(user, today)
                .map { overview ->
                    session.state.value.copy(items = overview.open, allSlots = overview.slots, isLoading = false)
                }.catch { error ->
                    emit(session.state.value.copy(isLoading = false, errorMessage = messageOf(error)))
                }.collect { next -> session.state.value = next }
        }
        // Das Kontaktmenü am Rednernamen braucht die Nummern sofort, nicht erst beim Anlegen einer Anfrage.
        loadReference()
        openPendingDraft()
    }

    /** Öffnet „Anfrage ohne Tag“ mit Redner und Vortrag aus [target]; nur für Planer, genau einmal. */
    fun openDraftFor(target: RequestTarget) {
        pendingTarget = target
        openPendingDraft()
    }

    private fun openPendingDraft() {
        val target = pendingTarget ?: return
        if (session.user == null) return
        val state = session.state.value
        if (!state.canEdit) {
            pendingTarget = null
            return
        }
        if (!referenceLoaded) return
        pendingTarget = null
        draft.newRequestWith(draftFor(target, state.speakers, state.externalSpeakers, state.talks, session.today))
    }

    /**
     * Redner und Vorträge für das Kontaktmenü und „Anfrage ohne Tag“, einmalig gelesen statt laufend abgefragt
     * (CP-189); für Auswahl und Kontakt reicht dieser Stand. Nach einem Fehler versucht es der Dialog erneut.
     */
    private fun loadReference() {
        val user = session.user ?: return
        if (referenceLoaded || referenceJob?.isActive == true || !session.state.value.canEdit) return
        referenceJob = viewModelScope.launch {
            runCatching {
                Triple(
                    reference.members(user).first(),
                    reference.externals(user).first(),
                    reference.catalog(user).first(),
                )
            }.onSuccess { (members, externals, talks) ->
                referenceLoaded = true
                session.state.update {
                    it.copy(
                        speakers = members.speakers,
                        externalSpeakers = externals,
                        talks = talks,
                    )
                }
                openPendingDraft()
            }.onFailure { error ->
                session.state.update { it.copy(errorMessage = messageOf(error)) }
            }
        }
    }

    fun selectFilter(filter: RequestFilter) = session.state.update { it.copy(filter = filter) }

    /** Shows all requests and highlights [requestId] for [FOCUS_MILLIS] once the list is loaded (jump from a slot). */
    fun focusRequest(requestId: String) {
        session.state.update { it.copy(filter = RequestFilter.ALL, focusedRequestId = requestId) }
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            session.state.first { !it.isLoading }
            delay(FOCUS_MILLIS)
            session.state.update { it.copy(focusedRequestId = null) }
        }
    }

    fun dismissDialog() {
        if (!session.state.value.isSaving) session.state.update { it.copy(dialog = null) }
    }

    fun dismissError() = session.state.update { it.copy(errorMessage = null) }

    companion object {
        const val FOCUS_MILLIS = 3_000L
    }
}
