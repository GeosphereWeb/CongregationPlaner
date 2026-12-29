package de.geosphere.congregationplaner.talk.domain.model

import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.isAbsent

/**
 * The name of the first member who is newly put on a day of their absence by changing [original] into [edited];
 * `null` if there is none. A member who already was on that day stays allowed, so that the slot can still be edited.
 */
fun newlyAbsent(original: TalkSlot?, edited: TalkSlot, absences: List<Absence>): String? {
    val before = original?.let { setOf(it.speakerMemberId to it.date, it.chairmanMemberId to it.date) }.orEmpty()
    val after = listOf(
        edited.speakerMemberId to personName(edited.speakerLastName, edited.speakerFirstName),
        edited.chairmanMemberId to personName(edited.chairmanLastName, edited.chairmanFirstName),
    )
    return after.firstOrNull { (memberId, _) ->
        memberId != null && (memberId to edited.date) !in before && absences.isAbsent(memberId, edited.date)
    }?.second
}

/** The names of the speaker and chairman of this slot who are absent on its day. */
fun TalkSlot.absentNames(absences: List<Absence>): List<String> = listOfNotNull(
    speakerMemberId?.takeIf { absences.isAbsent(it, date) }?.let { personName(speakerLastName, speakerFirstName) },
    chairmanMemberId?.takeIf { absences.isAbsent(it, date) }?.let { personName(chairmanLastName, chairmanFirstName) },
).distinct()

private fun personName(lastName: String?, firstName: String?): String =
    listOfNotNull(lastName, firstName).filter { it.isNotBlank() }.joinToString(", ")
