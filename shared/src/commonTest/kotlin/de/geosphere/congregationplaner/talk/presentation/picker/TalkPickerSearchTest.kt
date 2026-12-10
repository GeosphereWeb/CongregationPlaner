package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkPickerSearchTest {
    private val day = LocalDate(2026, 12, 6)
    private val talks = listOf(
        Talk(12, "Der Weg zum Glück"),
        Talk(120, "Hoffnung für die Zukunft"),
        Talk(31, "Glück im Alltag"),
        Talk(40, listOf(TalkVersion("Pausierter Vortrag", validTo = LocalDate(2000, 1, 1)))),
    )

    @Test
    fun `empty query lists every active talk`() {
        assertEquals(listOf(12, 120, 31), talks.matching("  ", day).map { it.number })
    }

    @Test
    fun `number matches the start and the title matches anywhere ignoring case`() {
        assertEquals(listOf(12, 120), talks.matching("12", day).map { it.number })
        assertEquals(listOf(12, 31), talks.matching("glück", day).map { it.number })
    }

    @Test
    fun `inactive talks are never offered`() {
        assertEquals(emptyList(), talks.matching("40", day))
        assertEquals(emptyList(), talks.matching("pausiert", day))
    }

    @Test
    fun `the query becomes a free entry when it is not blank and short enough`() {
        assertEquals("Sondervortrag", freeEntryOf("  Sondervortrag ", maxLength = 20))
        assertEquals(null, freeEntryOf("   ", maxLength = 20))
        assertEquals(null, freeEntryOf("x".repeat(21), maxLength = 20))
        assertEquals("x".repeat(20), freeEntryOf("x".repeat(20), maxLength = 20))
    }
}
