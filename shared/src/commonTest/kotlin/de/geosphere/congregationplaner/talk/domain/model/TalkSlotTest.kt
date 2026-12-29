package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkSlotTest {
    private val slot = TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0))

    @Test
    fun `only a title entered by hand is offered for editing`() {
        assertEquals("Ein weises Herz", slot.copy(talkTitle = "Ein weises Herz").freeTalkTitle)
        assertEquals("", slot.copy(talkNumber = 73, talkTitle = "Ein weises Herz").freeTalkTitle)
        assertEquals("", slot.freeTalkTitle)
    }
}
