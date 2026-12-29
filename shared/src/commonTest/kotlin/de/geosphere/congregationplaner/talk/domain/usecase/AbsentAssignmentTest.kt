package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.absentNames
import de.geosphere.congregationplaner.talk.domain.model.newlyAbsent
import de.geosphere.congregationplaner.user.domain.model.Absence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AbsentAssignmentTest {
    private val day = LocalDate(2027, 1, 17)
    private val free = TalkSlot(day, LocalTime(10, 0))
    private val spoken = free.copy(speakerMemberId = "m", speakerLastName = "Muster", speakerFirstName = "Max")
    private val chaired = free.copy(chairmanMemberId = "m", chairmanLastName = "Muster", chairmanFirstName = "Max")
    private val absences = listOf(Absence("a", "m", day, day))

    @Test
    fun newAbsentSpeakerIsRejected() {
        assertEquals("Muster, Max", newlyAbsent(free, spoken, absences))
        assertEquals("Muster, Max", newlyAbsent(null, spoken, absences))
    }

    @Test
    fun newAbsentChairmanIsRejected() {
        assertEquals("Muster, Max", newlyAbsent(free, chaired, absences))
    }

    @Test
    fun unchangedAbsentSpeakerCanStillBeSaved() {
        assertNull(newlyAbsent(spoken, spoken.copy(note = "Beamer"), absences))
    }

    @Test
    fun movingTheDateOntoAnAbsenceIsRejected() {
        val before = spoken.copy(date = LocalDate(2027, 1, 10))

        assertEquals("Muster, Max", newlyAbsent(before, spoken, absences))
    }

    @Test
    fun presentPeopleAreAccepted() {
        assertNull(newlyAbsent(free, spoken, emptyList()))
    }

    @Test
    fun absentPeopleOfASlotAreNamed() {
        val both = spoken.copy(chairmanMemberId = "c", chairmanLastName = "Berg", chairmanFirstName = "")

        assertEquals(listOf("Muster, Max", "Berg"), both.absentNames(absences + Absence("b", "c", day, day)))
        assertEquals(emptyList(), both.copy(date = LocalDate(2027, 1, 24)).absentNames(absences))
    }
}
