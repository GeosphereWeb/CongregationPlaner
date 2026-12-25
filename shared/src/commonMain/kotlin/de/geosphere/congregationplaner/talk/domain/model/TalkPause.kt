package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * A time in which a talk should not be given: from [from] to [to], both inclusive. `null` means open on that side;
 * without both bounds the talk is permanently inactive.
 */
data class TalkPause(val from: LocalDate? = null, val to: LocalDate? = null) {
    /** The end is not before the start. */
    val isValid: Boolean get() = from == null || to == null || from <= to

    fun covers(date: LocalDate): Boolean = (from == null || from <= date) && (to == null || date <= to)
}
