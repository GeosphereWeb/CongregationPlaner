package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RequestContactTest {
    private val day = LocalDate(2026, 12, 6)
    private val speakers = listOf(Speaker("m1", "Muster", "Max", mobilePhone = "0170 1234567"))
    private val externals = listOf(ExternalSpeaker("e1", "Extern", "Eva", "Nord", mobilePhone = "0171 7654321"))

    private fun open(request: SpeakerRequest, slot: TalkSlot? = null) = OpenRequest(request, slot, false, false)

    @Test
    fun `request with day uses the speaker of the slot`() {
        val slot = TalkSlot(day, LocalTime(10, 0), speakerMemberId = "m1", requestId = "r1")

        val contact = requestContact(open(SpeakerRequest("r1", day), slot), speakers, externals)

        assertEquals("tel:+491701234567", contact?.mobileCallUri)
    }

    @Test
    fun `request without day uses its own speaker id`() {
        val request = SpeakerRequest("u1", day, externalSpeakerId = "e1", speakerLastName = "Extern")

        assertEquals("tel:+491717654321", requestContact(open(request), speakers, externals)?.mobileCallUri)
    }

    @Test
    fun `free-typed speaker has no contact`() {
        val request = SpeakerRequest("u2", day, speakerLastName = "Huber (Nord)")

        assertNull(requestContact(open(request), speakers, externals))
    }

    @Test
    fun `directory speaker comes from the slot or else from the request`() {
        val slot = TalkSlot(day, LocalTime(10, 0), externalSpeakerId = "e1", requestId = "r1")

        assertEquals("e1", requestDirectorySpeakerId(open(SpeakerRequest("r1", day), slot)))
        assertEquals("e1", requestDirectorySpeakerId(open(SpeakerRequest("u1", day, externalSpeakerId = "e1"))))
    }

    @Test
    fun `members and free-typed speakers have no directory entry`() {
        assertNull(requestDirectorySpeakerId(open(SpeakerRequest("u1", day, speakerMemberId = "m1"))))
        assertNull(requestDirectorySpeakerId(open(SpeakerRequest("u2", day, speakerLastName = "Huber (Nord)"))))
    }
}
