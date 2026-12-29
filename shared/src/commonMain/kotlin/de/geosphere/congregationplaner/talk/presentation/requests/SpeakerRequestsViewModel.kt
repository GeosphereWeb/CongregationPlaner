package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.presentation.text.UiText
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
import de.geosphere.congregationplaner.talk.domain.model.deferredRequestFor
import de.geosphere.congregationplaner.talk.domain.model.filterCounts
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.AcceptSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.AddContactAttemptUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.AssignRequestToDateUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeclineSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeferSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteContactAttemptUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveOpenRequestsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ReleaseRequestDateUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.RestoreSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ResumeSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.RevertContactedUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.UndoAcceptSpeakerRequestUseCase
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.usecase.ObserveCongregationAbsencesUseCase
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

/** The open dialog of the overview; `null` in the state means: none. */
sealed interface RequestDialog {
    /** Contact form; [request] gives the history, [form] the inputs. */
    data class Contact(val request: SpeakerRequest, val form: ContactForm) : RequestDialog

    data class Assign(val request: SpeakerRequest) : RequestDialog

    data class Decline(val open: OpenRequest) : RequestDialog

    /** Asks before taking a done [step] of [open] back. */
    data class RevertStep(val open: OpenRequest, val step: RequestStep) : RequestDialog

    /** Sets [open] aside; [openedNote] and [openedRemindOn] are the inputs the page opened with. */
    data class Defer(
        val open: OpenRequest,
        val note: String,
        val remindOn: LocalDate?,
        val openedNote: String = note,
        val openedRemindOn: LocalDate? = remindOn,
    ) : RequestDialog {
        val isDirty: Boolean get() = note != openedNote || remindOn != openedRemindOn
    }

    /**
     * New request without day; speaker and talk are in the [draft] so that the selection works as in the slot. [opened]
     * is
     * the draft at opening; `copy` keeps it.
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
    /** Absences of the members (CP-304). */
    val absences: List<Absence> = emptyList(),
    val dialog: RequestDialog? = null,
    val errorMessage: UiText? = null,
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

    /** Requests set aside are sorted by their reminder, those without one last. */
    val visibleItems: List<OpenRequest>
        get() {
            val matching = items.filter(filter::matches)
            return if (filter == RequestFilter.DEFERRED) {
                matching.sortedWith(compareBy(nullsLast()) { it.request.remindOn })
            } else {
                matching
            }
        }

    val hasDueDeferred: Boolean get() = items.any { it.isDeferred && it.reminderDue }

    /** Deferred requests have their own view behind the switch above the list. */
    val showsDeferred: Boolean get() = filter == RequestFilter.DEFERRED

    /** The chips of the open view. */
    val filters: List<RequestFilter> get() = RequestFilter.entries - RequestFilter.DEFERRED

    val showsEmptyState: Boolean get() = !isLoading && visibleItems.isEmpty()

    /** Nothing open at all, as opposed to nothing under the chosen filter. */
    val showsNoOpenRequests: Boolean get() = items.isEmpty() || filter == RequestFilter.ALL

    val counts: Map<RequestFilter, Int> get() = filterCounts(items)

    /** The request set aside for the speaker chosen on the new-request page. */
    val draftDeferred: SpeakerRequest?
        get() = (dialog as? RequestDialog.New)?.let { new -> deferredRequestFor(new.draft, items.map { it.request }) }

    /** The request whose contact form is open, for name and congregation on the page. */
    val contactSubject: OpenRequest?
        get() = (dialog as? RequestDialog.Contact)?.let { contact ->
            items.firstOrNull {
                it.request.id ==
                    contact.request.id
            }
        }
}

/** The use cases that change a request. */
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

/** The use cases that set a request aside and take it back. */
@Inject
class RequestDeferUseCases(val defer: DeferSpeakerRequestUseCase, val resume: ResumeSpeakerRequestUseCase)

/** Speakers and talks for the dialog "request without day". */
@Inject
class RequestReferenceUseCases(
    val members: ObserveTalkMembersUseCase,
    val externals: ObserveExternalSpeakersUseCase,
    val catalog: ObserveCongregationTalksUseCase,
    val absences: ObserveCongregationAbsencesUseCase,
)

/**
 * Overview of the open speaker requests (ADR-0039): planners change them, helpers only see them. The changes are in
 * [changes] (existing requests) and [draft] (new request without day).
 */
@Inject
class SpeakerRequestsViewModel(
    private val observeOpen: ObserveOpenRequestsUseCase,
    changeUseCases: SpeakerRequestChangeUseCases,
    stepUseCases: RequestStepUseCases,
    deferUseCases: RequestDeferUseCases,
    private val reference: RequestReferenceUseCases,
    private val policy: TalkSchedulePermissionPolicy,
) : ViewModel() {
    private val session = SpeakerRequestsSession(viewModelScope, Clock.System.todayIn(TimeZone.currentSystemDefault()))
    val uiState = session.uiState

    val changes = RequestChangesHolder(session, changeUseCases)
    val contact = RequestContactHolder(session, changeUseCases, stepUseCases)
    val steps = RequestStepHolder(session, changeUseCases, stepUseCases)
    val deferral = RequestDeferHolder(session, deferUseCases)
    val draft = RequestDraftHolder(session, changeUseCases.save) { loadReference() }

    private var observeJob: Job? = null
    private var focusJob: Job? = null
    private var referenceJob: Job? = null
    private var absencesJob: Job? = null
    private var referenceLoaded = false

    // Observed, not read once: assigning a day must not rely on a partial first snapshot.
    private fun observeAbsences(user: AppUser) {
        absencesJob?.cancel()
        if (!session.state.value.canEdit) return
        absencesJob = viewModelScope.launch {
            reference.absences(user)
                .catch { error -> session.state.update { it.copy(errorMessage = messageOf(error)) } }
                .collect { absences -> session.state.update { it.copy(absences = absences) } }
        }
    }

    /** Speaker and talk from the talk history; the dialog opens as soon as speakers and talks are loaded. */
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
        observeAbsences(user)
        observeJob = viewModelScope.launch {
            observeOpen(user, today)
                .map { overview ->
                    session.state.value.copy(items = overview.open, allSlots = overview.slots, isLoading = false)
                }.catch { error ->
                    emit(session.state.value.copy(isLoading = false, errorMessage = messageOf(error)))
                }.collect { next -> session.state.value = next }
        }
        // The contact menu on the speaker name needs the numbers immediately, not only when creating a request.
        loadReference()
        openPendingDraft()
    }

    /** Opens "request without day" with speaker and talk from [target]; only for planners, exactly once. */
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
     * Speakers and talks for the contact menu and "request without day", read once instead of queried continuously
     * (CP-189); this state is enough for selection and contact. After an error the dialog tries again.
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
