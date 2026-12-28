package de.geosphere.congregationplaner.user.presentation.access

import kotlin.test.Test
import kotlin.test.assertEquals

class ApprovalMessageTest {

    @Test
    fun `the email is highlighted`() {
        val message = accountMessage("Dein Konto name@beispiel.de wurde angelegt.", "name@beispiel.de")

        assertEquals("Dein Konto name@beispiel.de wurde angelegt.", message.text)
        val span = message.spanStyles.single()
        assertEquals("name@beispiel.de", message.text.substring(span.start, span.end))
    }

    @Test
    fun `without an email nothing is highlighted`() {
        assertEquals(0, accountMessage("Dein Konto  wurde angelegt.", "").spanStyles.size)
    }
}
