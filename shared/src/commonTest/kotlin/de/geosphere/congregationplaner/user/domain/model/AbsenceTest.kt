package de.geosphere.congregationplaner.user.domain.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AbsenceTest {
    @Test
    fun coversBothEndsAcrossTheYear() {
        val absence = Absence(memberId = "m", from = LocalDate(2026, 12, 30), to = LocalDate(2027, 1, 2))
        assertTrue(absence.covers(LocalDate(2026, 12, 30)))
        assertTrue(absence.covers(LocalDate(2027, 1, 2)))
        assertFalse(absence.covers(LocalDate(2027, 1, 3)))
        assertTrue(listOf(absence).isAbsent("m", LocalDate(2027, 1, 1)))
        assertFalse(listOf(absence).isAbsent("other", LocalDate(2027, 1, 1)))
    }

    @Test
    fun absentOnNamesTheMembersOfThatDay() {
        val day = LocalDate(2027, 1, 17)
        val absences = listOf(Absence("a", "m", day, day), Absence("b", "n", day, day), Absence("c", "o", day, day))

        assertEquals(setOf("m", "n", "o"), absences.absentOn(day))
        assertEquals(emptySet(), absences.absentOn(LocalDate(2027, 1, 18)))
    }
}
