package de.geosphere.congregationplaner.user.presentation.absence

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_error_connection
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.knownText
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AbsenceException
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.AbsencePolicy
import de.geosphere.congregationplaner.user.domain.usecase.AddAbsenceOutcome
import de.geosphere.congregationplaner.user.domain.usecase.AddAbsenceUseCase
import de.geosphere.congregationplaner.user.domain.usecase.DeleteAbsenceUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveAbsencesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/** A member whose absences admins and planners may maintain. */
data class AbsencePerson(val id: String, val name: String)

data class AbsenceUiState(
    val today: LocalDate = LocalDate.fromEpochDays(0),
    val memberId: String = "",
    /** The members to choose from; empty without a selection. */
    val persons: List<AbsencePerson> = emptyList(),
    /** `null` while loading and after a failed load. */
    val absences: List<Absence>? = null,
    /** The window with the calendar is open. */
    val isAdding: Boolean = false,
    val month: YearMonth = today.yearMonth,
    /** The first selected day; [end] is `null` while only one day is selected. */
    val start: LocalDate? = null,
    val end: LocalDate? = null,
    val isSaving: Boolean = false,
    /** Admins and planners: the member is scheduled on these days; waiting for the confirmation. */
    val confirmDays: List<LocalDate>? = null,
    /** The member is scheduled on these days and may not record the absence. */
    val blockedDays: List<LocalDate>? = null,
    val errorMessage: UiText? = null,
) {
    val isDirty: Boolean get() = start != null
    val selectedDays: Set<LocalDate> get() = start?.let { daysOf(it, end ?: it) }.orEmpty()
    val markedDays: Set<LocalDate> get() = absences.orEmpty().flatMap { daysOf(it.from, it.to) }.toSet()

    /** The days of the shown month that can still be chosen. */
    val selectableDays: Set<LocalDate>
        get() = daysOf(month.firstDay, month.lastDay).filter { it >= today }.toSet()
    val canGoBack: Boolean get() = month > today.yearMonth
}

@Inject
class AbsenceViewModel(
    private val observeAbsences: ObserveAbsencesUseCase,
    private val addAbsence: AddAbsenceUseCase,
    private val deleteAbsence: DeleteAbsenceUseCase,
    private val observeMembers: ObserveMembersUseCase,
    private val policy: AbsencePolicy,
) : ViewModel() {
    private var user: AppUser? = null
    private var absencesJob: Job? = null

    // Counts the members shown: a save that is still running must not reach the next one.
    private var shown = 0
    private var personsJob: Job? = null
    private val mutableUiState = MutableStateFlow(AbsenceUiState())
    val uiState = mutableUiState.asStateFlow()

    /** The window with the month calendar. */
    val calendar = AbsenceCalendar(mutableUiState)

    /**
     * Shows the absences of [memberId]; with [withPersons] admins and planners can switch to another member. A changed
     * member starts with a closed window; a new [today] keeps the selected days.
     */
    fun bind(user: AppUser, memberId: String, today: LocalDate, withPersons: Boolean) {
        val changed = this.user?.uid != user.uid || boundMemberId != memberId
        this.user = user
        boundMemberId = memberId
        if (changed) {
            show(memberId, today)
        } else if (today != mutableUiState.value.today) {
            startOn(today)
        }
        personsJob?.cancel()
        val congregation = user.congregation
        if (withPersons && congregation != null && policy.isManager(user)) {
            personsJob = viewModelScope.launch {
                observeMembers(congregation).catch { mutableUiState.fail(it) }.collect { members ->
                    mutableUiState.update { state ->
                        state.copy(persons = members.map { AbsencePerson(it.uid, it.label) })
                    }
                }
            }
        }
    }

    // The member named by the caller; the selection may show another one.
    private var boundMemberId: String = ""

    private fun show(memberId: String, today: LocalDate) {
        val current = user ?: return
        shown++
        mutableUiState.update { AbsenceUiState(today = today, memberId = memberId, persons = it.persons) }
        observe(current, memberId, today)
    }

    // The app stayed open over midnight.
    private fun startOn(today: LocalDate) {
        val current = user ?: return
        mutableUiState.update { it.copy(today = today) }
        observe(current, mutableUiState.value.memberId, today)
    }

    private fun observe(current: AppUser, memberId: String, today: LocalDate) {
        absencesJob?.cancel()
        absencesJob = viewModelScope.launch {
            observeAbsences(current, memberId, today).catch { mutableUiState.fail(it) }.collect { absences ->
                mutableUiState.update { it.copy(absences = absences) }
            }
        }
    }

    fun selectPerson(id: String) {
        if (!mutableUiState.value.isSaving) show(id, mutableUiState.value.today)
    }

    fun dismissWarning() = mutableUiState.update { it.copy(confirmDays = null) }

    /** With [confirmed] admins and planners save although the member is scheduled. */
    fun save(confirmed: Boolean = false) {
        val current = user ?: return
        val state = mutableUiState.value
        val from = state.start ?: return
        if (state.isSaving) return
        mutableUiState.update {
            it.copy(isSaving = true, confirmDays = null, blockedDays = null, errorMessage = null)
        }
        val savingFor = shown
        viewModelScope.launch {
            val result =
                addAbsence(current, Absence("", state.memberId, from, state.end ?: from), state.today, confirmed)
            if (savingFor != shown) return@launch
            result.fold(
                onSuccess = { outcome ->
                    mutableUiState.update {
                        when (outcome) {
                            is AddAbsenceOutcome.Saved ->
                                it.copy(isSaving = false, isAdding = false).withoutSelection()
                            is AddAbsenceOutcome.NeedsConfirmation ->
                                it.copy(isSaving = false, confirmDays = outcome.days)
                        }
                    }
                },
                onFailure = { error ->
                    if (error is AbsenceException.Assigned) {
                        mutableUiState.update { it.copy(isSaving = false, blockedDays = error.days) }
                    } else {
                        mutableUiState.fail(error)
                    }
                },
            )
        }
    }

    fun delete(absence: Absence) {
        val current = user ?: return
        viewModelScope.launch { deleteAbsence(current, absence).onFailure(mutableUiState::fail) }
    }
}

internal fun AbsenceUiState.withoutSelection() =
    copy(start = null, end = null, blockedDays = null, confirmDays = null, errorMessage = null)

private fun daysOf(from: LocalDate, to: LocalDate): Set<LocalDate> =
    generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= to }.toSet()

// SDK and HTTP messages are technical and English; the usual cause is a missing connection.
private fun MutableStateFlow<AbsenceUiState>.fail(error: Throwable) = update {
    it.copy(isSaving = false, errorMessage = error.knownText() ?: UiText(Res.string.absence_error_connection))
}
