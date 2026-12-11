package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkPauseTest {
    private val march1 = LocalDate(2027, 3, 1)
    private val may31 = LocalDate(2027, 5, 31)

    @Test
    fun `pause bounds are inclusive`() {
        val pause = TalkPause(march1, may31)

        assertTrue(pause.covers(march1))
        assertTrue(pause.covers(may31))
        assertFalse(pause.covers(LocalDate(2027, 2, 28)))
        assertFalse(pause.covers(LocalDate(2027, 6, 1)))
    }

    @Test
    fun `an open pause covers everything on its open side`() {
        assertTrue(TalkPause().covers(march1))
        assertTrue(TalkPause(to = may31).covers(LocalDate(1990, 1, 1)))
        assertFalse(TalkPause(to = may31).covers(LocalDate(2027, 6, 1)))
        assertTrue(TalkPause(from = march1).covers(LocalDate(2099, 1, 1)))
        assertFalse(TalkPause(from = march1).covers(LocalDate(2027, 2, 28)))
    }

    @Test
    fun `a pause ending before it starts is invalid`() {
        assertFalse(TalkPause(from = may31, to = march1).isValid)
        assertTrue(TalkPause(from = march1, to = march1).isValid)
        assertTrue(TalkPause().isValid)
    }

    @Test
    fun `the country pause wins over the congregation`() {
        val talk = Talk(12, "A").copy(
            pause = TalkPause(march1, may31),
            congregationPause = TalkPause(to = LocalDate(2027, 4, 1)),
        )
        val may1 = LocalDate(2027, 5, 1)

        assertFalse(talk.isListedOn(may1))
        assertFalse(talk.isAvailableOn(may1))
        assertTrue(talk.isAvailableOn(LocalDate(2027, 6, 1)))
    }

    @Test
    fun `the congregation pause only takes away from the listed talks`() {
        val talk = Talk(12, "A").copy(congregationPause = TalkPause(march1, may31))

        assertTrue(talk.isListedOn(march1))
        assertFalse(talk.isAvailableOn(march1))
        assertTrue(talk.isAvailableOn(LocalDate(2027, 6, 1)))
    }
}
