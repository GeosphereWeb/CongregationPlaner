package de.geosphere.congregationplaner.talk.presentation.common

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_call_landline
import congregationplaner.shared.generated.resources.contact_call_mobile
import congregationplaner.shared.generated.resources.contact_kind_email
import congregationplaner.shared.generated.resources.contact_kind_whatsapp
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContactMenuEntriesTest {
    private val full = SpeakerContact("0170 1234567", "089 123456", "eva@example.org")

    @Test
    fun `all channels in fixed order`() {
        val entries = contactMenuEntries(full, includeCalls = true)

        assertEquals(
            listOf(
                Res.string.contact_call_mobile,
                Res.string.contact_call_landline,
                Res.string.contact_kind_whatsapp,
                Res.string.contact_kind_email,
            ),
            entries.map { it.label },
        )
        assertEquals(
            listOf(ContactKind.CALL, ContactKind.CALL, ContactKind.WHATSAPP, ContactKind.EMAIL),
            entries.map { it.kind },
        )
        assertEquals("https://wa.me/491701234567", entries[2].uri)
        assertEquals("mailto:eva@example.org", entries[3].uri)
    }

    @Test
    fun `desktop leaves out calls`() {
        val entries = contactMenuEntries(full, includeCalls = false)

        assertEquals(listOf(Res.string.contact_kind_whatsapp, Res.string.contact_kind_email), entries.map { it.label })
    }

    @Test
    fun `no contact or nothing usable gives no entries`() {
        assertTrue(contactMenuEntries(null, includeCalls = true).isEmpty())
        assertTrue(contactMenuEntries(SpeakerContact(landlinePhone = "089 123456"), false).isEmpty())
    }
}
