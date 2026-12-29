package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_slots_not_loaded
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.talk.domain.model.MessageSender
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.deferredRequestFor
import de.geosphere.congregationplaner.talk.domain.model.replacesDeferredRequests
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkYearUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Talk planning of the signed-in user's congregation. The ViewModel holds slot list, filter and year; editor, selection
 * in the editor, saving and year management are handled by the state holders (ADR-0025).
 */
@Inject
class TalkScheduleViewModel(
    private val observeYear: ObserveTalkYearUseCase,
    slotChangeUseCases: SlotChangeUseCases,
    yearSetupUseCases: YearSetupUseCases,
    referenceUseCases: ScheduleReferenceUseCases,
    private val permissionPolicy: TalkSchedulePermissionPolicy,
    private val userPolicy: UserPermissionPolicy,
) : ViewModel() {
    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val session = TalkScheduleSession(
        // The WhatsApp links and the check of the talk in the editor follow every change of slots, speakers, templates,
        // sender
        // and talk list.
        UiStateStore(TalkScheduleUiState(year = currentWeekYear(today))) { state ->
            state.copy(
                editor = state.editor?.let { editor ->
                    editor.copy(
                        talkCheck = referenceUseCases.checkSlotTalk(editor.slot, state.talks),
                        deferred = deferredRequestFor(editor.slot, state.deferredRequests),
                        deletesDeferred = editor.slot.replacesDeferredRequests(editor.original, today),
                    )
                },
                whatsAppMessages = state.slots.associate { slot ->
                    slot.id to referenceUseCases.buildWhatsAppMessages(
                        slot,
                        slotContact(slot, state.speakers, state.externalSpeakers),
                        state.messageTemplates,
                        state.messageSender,
                        state.congregation,
                        today,
                    )
                },
            )
        },
        viewModelScope,
        permissionPolicy,
    )
    private val store get() = session.store
    val uiState: StateFlow<TalkScheduleUiState> = session.store.state

    val editor = SlotEditorHolder(session, today)
    val picker = SlotPickerHolder(session, editor)
    val changes = SlotChangesHolder(session, slotChangeUseCases, today, ::changeYear)
    val yearSetup = YearSetupHolder(session, yearSetupUseCases)
    val planningSettings = PlanningSettingsHolder(session, referenceUseCases)
    val reassign = ReassignHolder(session, slotChangeUseCases.reassignTalk)
    private val referenceData = ScheduleReferenceDataLoader(session, referenceUseCases)

    init {
        // Read once per opened editor instead of observed, to spare the Firestore quota.
        viewModelScope.launch {
            uiState.map { state -> state.editor?.takeIf { state.canPlan }?.let { it.original?.id ?: "new" } }
                .distinctUntilChanged()
                .collectLatest { opened ->
                    val user = session.user
                    if (opened != null && user != null) {
                        val requests = referenceUseCases.loadDeferredRequests(user)
                        store.update { it.copy(deferredRequests = requests) }
                    }
                }
        }
    }

    private var slotsJob: Job? = null
    private var observedCongregation: CongregationRef? = null
    private var observedYear: Int? = null
    private var observing = false

    fun onCurrentUserChanged(user: AppUser) {
        session.user = user
        val canView = permissionPolicy.canViewTalkPlanning(user)
        val canPlan = permissionPolicy.canPlanTalks(user)
        store.update {
            it.copy(
                canView = canView,
                canPlan = canPlan,
                canViewMembers = canView && userPolicy.canViewMembers(user),
                messageSender = MessageSender(user.profile.firstName, user.profile.lastName),
                editor = it.editor?.takeIf { editor -> canView && (canPlan || !editor.isNew) },
            )
        }
        referenceData.observe(user)
        observeSlots()
    }

    /** A slot in the list was tapped: while rescheduling it is the target day, otherwise it opens. */
    fun selectSlot(slot: TalkSlot) = if (store.value.reassign != null) reassign.pickTarget(slot) else editor.edit(slot)

    /** Adds a state to the filter or removes it; several states add up. */
    fun toggleStatusFilter(status: SlotStatus) = store.update { state ->
        val filter = if (status in state.statusFilter) state.statusFilter - status else state.statusFilter + status
        state.copy(statusFilter = filter)
    }

    fun changeYear(year: Int) {
        if (year == store.value.year) return
        // A jump target from another year no longer applies; then the list shows the next slot again.
        store.update { it.copy(year = year, focusDate = it.focusDate?.takeIf { date -> date.year == year }) }
        observeSlots()
    }

    /** Shows the slot on [date]: switches to its year and remembers the day for the list jump. */
    fun showDate(date: LocalDate) {
        store.update { it.copy(focusDate = date) }
        changeYear(date.year)
    }

    fun dismissInfo() = store.update { it.copy(infoMessage = null) }

    /** Closes the error message; if it was a load error, loading is retried. */
    fun dismissError() {
        store.update { it.copy(errorMessage = null) }
        session.user?.let { user ->
            referenceData.observe(user)
            observeSlots()
        }
    }

    private fun observeSlots() {
        val user = session.user ?: return
        val congregation = user.congregation?.takeIf { permissionPolicy.canViewTalkPlanning(user) }
        val year = store.value.year
        if (observing && congregation == observedCongregation && year == observedYear) return

        slotsJob?.cancel()
        observedCongregation = congregation
        observedYear = year
        observing = true
        if (congregation == null) {
            store.update { it.copy(slots = emptyList(), isLoading = false) }
            return
        }
        store.update { it.copy(isLoading = true) }
        slotsJob = viewModelScope.launch {
            observeYear(user, year)
                .catch { exception ->
                    // The flow has ended; without resetting, observeSlots() would never load again.
                    observing = false
                    val message = exception.errorText(Res.string.planning_slots_not_loaded)
                    store.update { it.copy(isLoading = false, errorMessage = message) }
                }.collect { slots ->
                    store.update { it.withSlots(slots) }
                }
        }
    }
}
