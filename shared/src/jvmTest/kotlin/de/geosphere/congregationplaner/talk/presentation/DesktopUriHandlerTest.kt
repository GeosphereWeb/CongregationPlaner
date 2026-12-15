package de.geosphere.congregationplaner.talk.presentation

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopUriHandlerTest {
    @Test
    fun `a wa me link becomes a link to the whatsapp app`() {
        assertEquals(
            "whatsapp://send?phone=491701234567&text=Hallo%20Max",
            whatsAppAppUri("https://wa.me/491701234567?text=Hallo%20Max"),
        )
        assertEquals("whatsapp://send?phone=491701234567", whatsAppAppUri("https://wa.me/491701234567"))
        assertNull(whatsAppAppUri("mailto:max@example.org"))
    }

    @Test
    fun `whatsapp links open the app first`() {
        val opened = mutableListOf<String>()
        DesktopUriHandler { opened += it }.openUri("https://wa.me/491701234567?text=Hi")

        assertEquals(listOf("whatsapp://send?phone=491701234567&text=Hi"), opened)
    }

    @Test
    fun `without the whatsapp app the browser opens the wa me link`() {
        val opened = mutableListOf<String>()
        DesktopUriHandler { uri ->
            if (uri.startsWith("whatsapp:")) throw IOException("no app")
            opened += uri
        }.openUri("https://wa.me/491701234567?text=Hi")

        assertEquals(listOf("https://wa.me/491701234567?text=Hi"), opened)
    }

    @Test
    fun `other links open unchanged`() {
        val opened = mutableListOf<String>()
        DesktopUriHandler { opened += it }.openUri("mailto:max@example.org")

        assertEquals(listOf("mailto:max@example.org"), opened)
    }
}
