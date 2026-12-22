package de.geosphere.congregationplaner.talk.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidWhatsAppAttachmentSenderTest {
    private val tried = mutableListOf<String>()

    private fun recording(installed: (String) -> Boolean): (String) -> Boolean = { pkg ->
        tried += pkg
        installed(pkg)
    }

    @Test
    fun `the jid uses the WhatsApp domain`() {
        assertEquals("491701234567@s.whatsapp.net", whatsAppJid("491701234567"))
    }

    @Test
    fun `launching stops at the first installed app`() {
        assertTrue(launchFirst(WHATSAPP_PACKAGES, recording { true }))

        assertEquals(listOf("com.whatsapp"), tried)
    }

    @Test
    fun `launching falls through to WhatsApp Business`() {
        assertTrue(launchFirst(WHATSAPP_PACKAGES, recording { it == "com.whatsapp.w4b" }))

        assertEquals(listOf("com.whatsapp", "com.whatsapp.w4b"), tried)
    }

    @Test
    fun `launching fails when no WhatsApp is installed`() {
        assertFalse(launchFirst(WHATSAPP_PACKAGES, recording { false }))

        assertEquals(2, tried.size)
    }
}
