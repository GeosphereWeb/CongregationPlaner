package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.data.SendOutcome
import de.geosphere.congregationplaner.talk.data.WhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.CalendarFile
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SendWhatsAppTest {
    private val plain = WhatsAppMessage("Anfrage", "https://wa.me/49170?text=Hallo", "Hallo", "49170")
    private val withCalendar = plain.copy(calendar = CalendarFile("Vortrag-2027-01-17.ics", "BEGIN:VCALENDAR"))
    private val opened = mutableListOf<String>()

    private fun sender(outcome: () -> SendOutcome) = object : WhatsAppAttachmentSender {
        val sent = mutableListOf<WhatsAppMessage>()
        override fun send(message: WhatsAppMessage): SendOutcome {
            sent += message
            return outcome()
        }
    }

    @Test
    fun `without a calendar the link opens and the sender is not used`() {
        val sender = sender { SendOutcome.SENT }

        assertFalse(sendWhatsApp(plain, sender, opened::add))

        assertEquals(listOf(plain.uri), opened)
        assertTrue(sender.sent.isEmpty())
    }

    @Test
    fun `a sent message opens no link`() {
        assertFalse(sendWhatsApp(withCalendar, sender { SendOutcome.SENT }, opened::add))

        assertTrue(opened.isEmpty())
    }

    @Test
    fun `the open link outcome opens the link`() {
        assertFalse(sendWhatsApp(withCalendar, sender { SendOutcome.OPEN_LINK }, opened::add))

        assertEquals(listOf(plain.uri), opened)
    }

    @Test
    fun `the paste hint outcome opens the link and asks for the hint`() {
        assertTrue(sendWhatsApp(withCalendar, sender { SendOutcome.OPEN_LINK_WITH_PASTE_HINT }, opened::add))

        assertEquals(listOf(plain.uri), opened)
    }

    @Test
    fun `a failing sender falls back to the link`() {
        assertFalse(sendWhatsApp(withCalendar, sender { error("no activity") }, opened::add))

        assertEquals(listOf(plain.uri), opened)
    }
}
