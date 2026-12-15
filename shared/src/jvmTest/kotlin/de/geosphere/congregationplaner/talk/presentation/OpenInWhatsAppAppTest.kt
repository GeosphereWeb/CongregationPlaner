package de.geosphere.congregationplaner.talk.presentation

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OpenInWhatsAppAppTest {
    private val started = mutableListOf<List<String>>()

    private fun exitingWith(code: Int): (List<String>) -> Process = { command ->
        started += command
        FinishedProcess(code)
    }

    @Test
    fun `with the whatsapp app registered the link goes to url dll`() {
        assertTrue(openInWhatsAppApp("whatsapp://send?phone=49&text=Hi", isWindows = true, start = exitingWith(0)))

        assertEquals(
            listOf(
                listOf("reg", "query", "HKCR\\whatsapp"),
                listOf("rundll32", "url.dll,FileProtocolHandler", "whatsapp://send?phone=49&text=Hi"),
            ),
            started,
        )
    }

    @Test
    fun `without the whatsapp app nothing is opened`() {
        assertFalse(openInWhatsAppApp("whatsapp://send?phone=49", isWindows = true, start = exitingWith(1)))

        assertEquals(listOf(listOf("reg", "query", "HKCR\\whatsapp")), started)
    }

    @Test
    fun `other systems open nothing`() {
        assertFalse(openInWhatsAppApp("whatsapp://send?phone=49", isWindows = false, start = exitingWith(0)))

        assertEquals(emptyList(), started)
    }

    @Test
    fun `a command that cannot start opens nothing`() {
        val failing: (List<String>) -> Process = { throw IOException("no reg") }

        assertFalse(openInWhatsAppApp("whatsapp://send?phone=49", isWindows = true, start = failing))
    }

    private class FinishedProcess(private val code: Int) : Process() {
        override fun getOutputStream(): OutputStream = OutputStream.nullOutputStream()
        override fun getInputStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun waitFor(): Int = code
        override fun exitValue(): Int = code
        override fun destroy() = Unit
    }
}
