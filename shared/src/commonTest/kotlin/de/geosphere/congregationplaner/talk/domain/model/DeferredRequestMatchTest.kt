package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeferredRequestMatchTest {
    private val day = LocalDate(2026, 12, 28)
    private val slot = TalkSlot(LocalDate(2027, 1, 10), LocalTime(10, 0))
    private val base = SpeakerRequest("r1", day, deferredOn = day)

    @Test
    fun `member and external speaker match by their id`() {
        val member = base.copy(speakerMemberId = "m1", speakerLastName = "Muster")
        val external = base.copy(externalSpeakerId = "e1", speakerLastName = "Extern")

        assertEquals(member, deferredRequestFor(slot.copy(speakerMemberId = "m1"), listOf(member, external)))
        assertEquals(external, deferredRequestFor(slot.copy(externalSpeakerId = "e1"), listOf(member, external)))
    }

    @Test
    fun `a request that is not deferred or belongs to the slot is ignored`() {
        val open = base.copy(speakerMemberId = "m1", deferredOn = null)
        val own = base.copy(speakerMemberId = "m1")

        assertNull(deferredRequestFor(slot.copy(speakerMemberId = "m1"), listOf(open)))
        assertNull(deferredRequestFor(slot.copy(speakerMemberId = "m1", requestId = "r1"), listOf(own)))
    }

    @Test
    fun `a free name matches ignoring case and spaces`() {
        val free = base.copy(speakerLastName = "Huber", speakerFirstName = "")

        assertEquals(free, deferredRequestFor(slot.copy(speakerLastName = " huber "), listOf(free)))
        assertNull(deferredRequestFor(slot.copy(speakerLastName = "Huber", speakerFirstName = "Eva"), listOf(free)))
    }

    @Test
    fun `the same name with another directory id does not match`() {
        val external = base.copy(externalSpeakerId = "e1", speakerLastName = "Huber")

        assertNull(deferredRequestFor(slot.copy(externalSpeakerId = "e2", speakerLastName = "Huber"), listOf(external)))
        assertNull(deferredRequestFor(slot.copy(speakerLastName = "Huber"), listOf(external)))
        assertNull(deferredRequestFor(slot, listOf(external)))
    }

    @Test
    fun `the latest deferral wins`() {
        val old = base.copy(speakerMemberId = "m1", deferredOn = LocalDate(2026, 1, 1))
        val new = base.copy(id = "r2", speakerMemberId = "m1")

        assertEquals(new, deferredRequestFor(slot.copy(speakerMemberId = "m1"), listOf(old, new)))
    }
}
