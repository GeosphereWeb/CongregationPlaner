package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CheckSlotTalkUseCaseTest {
    private val check = CheckSlotTalkUseCase()
    private val talks = listOf(
        Talk(
            12,
            listOf(
                TalkVersion("Alt", validTo = LocalDate(2026, 12, 31)),
                TalkVersion("Neu", validFrom = LocalDate(2027, 1, 1)),
            ),
        ),
        Talk(40, listOf(TalkVersion("Pausiert", validTo = LocalDate(2000, 1, 1)))),
    )

    private fun slot(date: LocalDate, number: Int?, title: String?) =
        TalkSlot(date, LocalTime(10, 0), talkNumber = number, talkTitle = title)

    @Test
    fun `a future slot planned with the old title gets the new one offered`() {
        assertEquals("Neu", check(slot(LocalDate(2027, 2, 7), 12, "Alt"), talks).outdatedTitle)
    }

    @Test
    fun `held slots and slots with the valid title need no update`() {
        assertNull(check(slot(LocalDate(2026, 11, 15), 12, "Alt"), talks).outdatedTitle)
        assertNull(check(slot(LocalDate(2027, 2, 7), 12, "Neu"), talks).outdatedTitle)
        assertNull(check(slot(LocalDate(2027, 2, 7), null, "Frei"), talks).outdatedTitle)
        assertNull(check(slot(LocalDate(2027, 2, 7), 99, "Unbekannt"), talks).outdatedTitle)
    }

    @Test
    fun `a talk switched off here is reported apart from a withdrawn one`() {
        val disabled = talks.map { it.copy(disabledHere = true) }

        val valid = check(slot(LocalDate(2027, 2, 7), 12, "Neu"), disabled)
        assertEquals(12, valid.disabledNumber)
        assertNull(valid.inactiveNumber)

        val withdrawn = check(slot(LocalDate(2027, 2, 7), 40, "Pausiert"), disabled)
        assertEquals(40, withdrawn.inactiveNumber)
        assertNull(withdrawn.disabledNumber)
    }

    @Test
    fun `an inactive talk is reported and the list carries the titles of the day`() {
        val result = check(slot(LocalDate(2027, 2, 7), 40, "Pausiert"), talks)

        assertEquals(40, result.inactiveNumber)
        assertEquals(listOf("Neu", "Pausiert"), result.talksOnDate.map { it.titleOn(LocalDate(2027, 2, 7)) })
        assertNull(check(slot(LocalDate(2027, 2, 7), 12, "Neu"), talks).inactiveNumber)
    }
}
