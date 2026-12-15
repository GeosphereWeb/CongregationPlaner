package de.geosphere.congregationplaner.talk.presentation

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
    fun `whatsapp links open the app and never reach the browser`() {
        val app = mutableListOf<String>()
        val browser = mutableListOf<String>()
        DesktopUriHandler(browse = { browser += it }, openApp = { app.add(it) })
            .openUri("https://wa.me/491701234567?text=Hi")

        assertEquals(listOf("whatsapp://send?phone=491701234567&text=Hi"), app)
        assertEquals(emptyList(), browser)
    }

    @Test
    fun `without the whatsapp app the browser opens the wa me link`() {
        val browser = mutableListOf<String>()
        DesktopUriHandler(browse = { browser += it }, openApp = { false })
            .openUri("https://wa.me/491701234567?text=Hi")

        assertEquals(listOf("https://wa.me/491701234567?text=Hi"), browser)
    }

    @Test
    fun `other links open unchanged`() {
        val app = mutableListOf<String>()
        val browser = mutableListOf<String>()
        DesktopUriHandler(browse = { browser += it }, openApp = { app.add(it) }).openUri("mailto:max@example.org")

        assertEquals(listOf("mailto:max@example.org"), browser)
        assertEquals(emptyList(), app)
    }
}
