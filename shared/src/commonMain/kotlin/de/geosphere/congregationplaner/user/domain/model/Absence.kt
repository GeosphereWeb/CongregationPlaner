package de.geosphere.congregationplaner.user.domain.model

import kotlinx.datetime.LocalDate

/**
 * Days on which a member is not available for tasks (`…/congregation/{id}/absences/{id}`, ADR-0060); [from] and [to]
 * are both included.
 */
data class Absence(val id: String = "", val memberId: String, val from: LocalDate, val to: LocalDate) {
    fun covers(date: LocalDate): Boolean = date in from..to
}

fun List<Absence>.isAbsent(memberId: String, date: LocalDate): Boolean =
    any { it.memberId == memberId && it.covers(date) }

/** The members who are absent on [date]. */
fun List<Absence>.absentOn(date: LocalDate): Set<String> = filter { it.covers(date) }.map { it.memberId }.toSet()

/** Domain errors when recording absences; the messages are for logs, the UI translates the type. */
sealed class AbsenceException(message: String) : Exception(message) {
    class NotAllowed : AbsenceException("Not allowed to change this absence.")

    class InvalidRange : AbsenceException("The absence must not end before it starts or before today.")

    /** The member is scheduled on [days] and may not record the absence themselves. */
    class Assigned(val days: List<LocalDate>) : AbsenceException("The member is scheduled on $days.")
}
