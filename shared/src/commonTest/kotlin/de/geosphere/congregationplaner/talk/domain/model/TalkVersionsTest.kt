package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TalkVersionsTest {
    private fun day(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    @Test
    fun `titleOn uses the version covering the date`() {
        val talk = Talk(
            12,
            listOf(TalkVersion("Neu", validFrom = day(2027, 3, 1)), TalkVersion("Alt", validTo = day(2027, 2, 28))),
        )
        assertEquals("Alt", talk.titleOn(day(2027, 2, 28)))
        assertEquals("Neu", talk.titleOn(day(2027, 3, 1)))
    }

    @Test
    fun `a version is available on both boundaries`() {
        val talk = Talk(12, listOf(TalkVersion("A", day(2027, 1, 1), day(2027, 1, 31))))
        assertTrue(talk.isAvailableOn(day(2027, 1, 1)))
        assertTrue(talk.isAvailableOn(day(2027, 1, 31)))
        assertFalse(talk.isAvailableOn(day(2026, 12, 31)))
        assertFalse(talk.isAvailableOn(day(2027, 2, 1)))
    }

    @Test
    fun `a gap is not available and shows the last started title`() {
        val talk = Talk(
            12,
            listOf(TalkVersion("A", validTo = day(2027, 1, 31)), TalkVersion("B", validFrom = day(2027, 3, 1))),
        )
        assertFalse(talk.isAvailableOn(day(2027, 2, 15)))
        assertEquals("A", talk.titleOn(day(2027, 2, 15)))
    }

    @Test
    fun `a withdrawn talk keeps its last title`() {
        val talk = Talk(13, listOf(TalkVersion("A", validTo = day(2026, 12, 31))))
        assertEquals("A", talk.titleOn(day(2027, 5, 1)))
        assertFalse(talk.isAvailableOn(day(2027, 5, 1)))
    }

    @Test
    fun `before the first version the earliest title is shown`() {
        val talk = Talk(14, listOf(TalkVersion("Später", validFrom = day(2027, 1, 1))))
        assertEquals("Später", talk.titleOn(day(2026, 1, 1)))
        assertFalse(talk.isAvailableOn(day(2026, 1, 1)))
    }

    @Test
    fun `validation finds each problem`() {
        assertEquals(TalkVersionProblem.NO_VERSIONS, validateTalkVersions(emptyList()))
        assertEquals(TalkVersionProblem.TOO_MANY, validateTalkVersions(List(11) { TalkVersion("T") }))
        assertEquals(TalkVersionProblem.INVALID_TITLE, validateTalkVersions(listOf(TalkVersion("  "))))
        assertEquals(TalkVersionProblem.INVALID_TITLE, validateTalkVersions(listOf(TalkVersion("x".repeat(201)))))
        assertEquals(
            TalkVersionProblem.END_BEFORE_START,
            validateTalkVersions(listOf(TalkVersion("T", day(2027, 3, 1), day(2027, 2, 1)))),
        )
        assertEquals(
            TalkVersionProblem.OVERLAP,
            validateTalkVersions(
                listOf(TalkVersion("A", validTo = day(2027, 3, 1)), TalkVersion("B", validFrom = day(2027, 3, 1))),
            ),
        )
        assertNull(
            validateTalkVersions(
                listOf(TalkVersion("A", validTo = day(2027, 2, 28)), TalkVersion("B", validFrom = day(2027, 3, 1))),
            ),
        )
    }

    @Test
    fun `two open ended versions overlap`() {
        assertEquals(
            TalkVersionProblem.OVERLAP,
            validateTalkVersions(listOf(TalkVersion("A"), TalkVersion("B", validFrom = day(2027, 1, 1)))),
        )
    }
}
