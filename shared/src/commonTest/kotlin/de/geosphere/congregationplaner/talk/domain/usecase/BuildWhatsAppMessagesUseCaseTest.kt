package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.talk.domain.model.MessageSender
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BuildWhatsAppMessagesUseCaseTest {
    private val build = BuildWhatsAppMessagesUseCase(BuildTalkCalendarFileUseCase())
    private val congregation = CongregationMetadata(id = "cong1", name = "Musterstadt", hallAddress = "Hauptstr. 1")
    private val stamp = LocalDate(2026, 11, 1)
    private val slot = TalkSlot(
        LocalDate(2026, 11, 15),
        LocalTime(9, 5),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        externalSpeakerId = "e1",
        speakerLastName = "Extern",
        speakerFirstName = "Eva",
        speakerCongregation = "Nord",
    )
    private val sender = MessageSender("Paul", "Planer")
    private val contact = SpeakerContact(mobilePhone = "0170 1234567")

    @Test
    fun `every placeholder is filled from slot speaker and sender`() {
        val text = MessagePlaceholder.entries.joinToString("|") { it.key }

        assertEquals(
            "Eva|Extern|Sonntag|15.11.2026|2026|09:05|Nr. 12 – Der Weg zum Glück|12|Der Weg zum Glück|Paul|Planer",
            build.fill(text, build.values(slot, sender)),
        )
    }

    @Test
    fun `the year is the year of the planned slot`() {
        val values = build.values(slot.copy(date = LocalDate(2027, 1, 3)), sender)

        assertEquals("Planung für 2027", build.fill("Planung für {Jahr}", values))
    }

    @Test
    fun `unknown placeholders stay and a free talk has no number`() {
        val values = build.values(slot.copy(talkNumber = null, talkTitle = "Sondervortrag"), sender)

        assertEquals("{Gruß} Sondervortrag ()", build.fill("{Gruß} {Vortrag} ({Vortragsnummer})", values))
    }

    @Test
    fun `messages follow the template order and carry the encoded text`() {
        val templates = listOf(MessageTemplate("Kurz", "Hallo {Vorname}!"), MessageTemplate("Dank", "Danke & tschüß"))

        val messages = build(slot, contact, templates, sender, congregation, stamp)

        assertEquals(listOf("Kurz", "Dank"), messages.map { it.name })
        assertEquals("https://wa.me/491701234567?text=Hallo%20Eva%21", messages[0].uri)
        assertEquals("https://wa.me/491701234567?text=Danke%20%26%20tsch%C3%BC%C3%9F", messages[1].uri)
    }

    @Test
    fun `no messages without a mobile number`() {
        val landline = SpeakerContact(landlinePhone = "089 123456")
        assertTrue(build(slot, landline, DEFAULT_MESSAGE_TEMPLATES, sender, congregation, stamp).isEmpty())
        assertTrue(build(slot, null, DEFAULT_MESSAGE_TEMPLATES, sender, congregation, stamp).isEmpty())
    }

    @Test
    fun `the calendar is attached only to flagged templates`() {
        val templates = listOf(MessageTemplate("Anfrage", "Hallo"), MessageTemplate("Termin", "Bis bald", true))

        val messages = build(slot, contact, templates, sender, congregation, stamp)

        assertNull(messages[0].calendar)
        val calendar = assertNotNull(messages[1].calendar)
        assertEquals("Vortrag-2026-11-15.ics", calendar.fileName)
        assertTrue("SUMMARY:Öffentlicher Vortrag – Musterstadt" in calendar.content)
        assertTrue("LOCATION:Hauptstr. 1" in calendar.content)
    }

    @Test
    fun `messages carry the filled text and the phone number`() {
        val message = build(slot, contact, listOf(MessageTemplate("Kurz", "Hallo {Vorname}!")), sender, null, stamp)
            .single()

        assertEquals("Hallo Eva!", message.text)
        assertEquals("491701234567", message.phone)
    }

    @Test
    fun `the calendar is attached without a congregation`() {
        val message = build(slot, contact, listOf(MessageTemplate("Termin", "Hi", true)), sender, null, stamp).single()

        assertTrue("SUMMARY:Öffentlicher Vortrag\r\n" in assertNotNull(message.calendar).content)
    }
}
