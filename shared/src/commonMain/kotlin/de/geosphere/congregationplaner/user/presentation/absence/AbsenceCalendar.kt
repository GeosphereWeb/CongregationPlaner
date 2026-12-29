package de.geosphere.congregationplaner.user.presentation.absence

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/** Opening, paging and selecting days in the window for a new absence (state holder, ADR-0025). */
class AbsenceCalendar(private val state: MutableStateFlow<AbsenceUiState>) {
    fun open() = state.update {
        it.copy(isAdding = true, month = it.today.yearMonth).withoutSelection()
    }

    fun close() = state.update {
        if (it.isSaving) it else it.copy(isAdding = false).withoutSelection()
    }

    fun showPreviousMonth() = state.update {
        if (it.canGoBack) it.copy(month = it.month.minus(1, DateTimeUnit.MONTH)) else it
    }

    fun showNextMonth() = state.update { it.copy(month = it.month.plus(1, DateTimeUnit.MONTH)) }

    /** The first tap chooses a day, the second one spans a range in either order, the third one starts again. */
    fun pickDay(date: LocalDate) = state.update {
        val start = it.start
        when {
            it.isSaving || date < it.today -> it
            start == null || it.end != null -> it.withoutSelection().copy(start = date)
            else -> it.copy(start = minOf(start, date), end = maxOf(start, date), blockedDays = null)
        }
    }
}
