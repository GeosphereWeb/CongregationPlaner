package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * Eine Zeit, in der ein Vortrag nicht gehalten werden soll: von [from] bis [to], beide einschließlich. `null` heißt
 * offen auf dieser Seite; ohne beide Grenzen ist der Vortrag dauerhaft inaktiv.
 */
data class TalkPause(val from: LocalDate? = null, val to: LocalDate? = null) {
    /** Das Ende liegt nicht vor dem Beginn. */
    val isValid: Boolean get() = from == null || to == null || from <= to

    fun covers(date: LocalDate): Boolean = (from == null || from <= date) && (to == null || date <= to)
}
