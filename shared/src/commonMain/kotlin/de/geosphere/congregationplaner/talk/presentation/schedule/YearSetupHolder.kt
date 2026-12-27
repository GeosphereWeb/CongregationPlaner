package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_time_not_changed
import congregationplaner.shared.generated.resources.planning_year_not_created
import de.geosphere.congregationplaner.talk.domain.usecase.ChangeYearSlotTimesUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CreateYearSlotsUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime

/** The use cases that affect all slots of a year. */
@Inject
class YearSetupUseCases(val createYearSlots: CreateYearSlotsUseCase, val changeYearTimes: ChangeYearSlotTimesUseCase)

/** Creates the slots of a year and changes their time, each after a confirmation. */
class YearSetupHolder(private val session: TalkScheduleSession, private val useCases: YearSetupUseCases) {
    private val store get() = session.store

    /** Opens the confirmation; creation happens only after [create]. */
    fun askCreate() {
        if (store.value.isSaving || session.allowedUser() == null) return
        store.update { it.copy(confirmCreateYear = true, errorMessage = null, infoMessage = null) }
    }

    fun dismissCreate() = store.update { it.copy(confirmCreateYear = false) }

    /** Creates all missing weekend slots of the selected year; existing ones stay unchanged. */
    fun create() {
        if (store.value.isSaving) return
        val user = session.allowedUser() ?: return
        val year = store.value.year
        store.update { it.copy(confirmCreateYear = false, isSaving = true, errorMessage = null) }
        session.scope.launch {
            useCases.createYearSlots(user, year)
                .onSuccess { result ->
                    store.update { it.copy(isSaving = false, infoMessage = yearSlotsMessage(year, result)) }
                }.onFailure { session.fail(it, Res.string.planning_year_not_created) }
        }
    }

    /** Opens the dialog with the most frequent time of the year; changes happen only after [changeTime]. */
    fun askChangeTime() {
        if (store.value.isSaving || session.allowedUser() == null) return
        val initial = commonSlotTime(store.value.slots) ?: DEFAULT_YEAR_TIME
        store.update { it.copy(yearTimeDialog = initial, errorMessage = null, infoMessage = null) }
    }

    /** Changes the time in the open dialog; without a dialog everything stays as it is. */
    fun selectTime(time: LocalTime) = store.update { state ->
        state.yearTimeDialog?.let { state.copy(yearTimeDialog = time) } ?: state
    }

    fun dismissTime() = store.update { it.copy(yearTimeDialog = null) }

    /** Sets the chosen time on all slots of the selected year. */
    fun changeTime() {
        val time = store.value.yearTimeDialog ?: return
        if (store.value.isSaving) return
        val user = session.allowedUser() ?: return
        val year = store.value.year
        store.update { it.copy(yearTimeDialog = null, isSaving = true, errorMessage = null) }
        session.scope.launch {
            useCases.changeYearTimes(user, year, time)
                .onSuccess { changed ->
                    store.update { it.copy(isSaving = false, infoMessage = yearTimeMessage(year, changed, time)) }
                }.onFailure { session.fail(it, Res.string.planning_time_not_changed) }
        }
    }

    private companion object {
        val DEFAULT_YEAR_TIME = LocalTime(10, 0)
    }
}
