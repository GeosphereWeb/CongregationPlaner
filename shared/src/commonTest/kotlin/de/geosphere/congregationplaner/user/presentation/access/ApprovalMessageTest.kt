package de.geosphere.congregationplaner.user.presentation.access

import kotlin.test.Test
import kotlin.test.assertEquals

class ApprovalMessageTest {

    @Test
    fun `approval message names the account and highlights the email`() {
        val message = approvalMessage("name@beispiel.de")

        assertEquals(
            "Dein Konto name@beispiel.de wurde angelegt, ist aber noch nicht freigegeben. " +
                "Bitte wende dich an den Admin deiner Versammlung.",
            message.text,
        )
        val span = message.spanStyles.single()
        assertEquals("name@beispiel.de", message.text.substring(span.start, span.end))
    }

    @Test
    fun `global admin message names the account and does not mention a congregation admin`() {
        val message = globalAdminMessage("name@beispiel.de")

        assertEquals(
            "Dein Konto name@beispiel.de ist noch nicht als globaler Admin eingetragen. Globale Admins gehören zu " +
                "keiner Versammlung; eintragen kann dich nur der Betreiber der App. Gehörst du zu einer Versammlung, " +
                "melde dich ab und wähle sie bei der Anmeldung.",
            message.text,
        )
        val span = message.spanStyles.single()
        assertEquals("name@beispiel.de", message.text.substring(span.start, span.end))
    }

    @Test
    fun `approval message without an email still reads as a sentence`() {
        assertEquals(true, approvalMessage("").text.startsWith("Dein Konto  wurde angelegt"))
    }

    @Test
    fun `join verification message names the account and asks to open the link`() {
        val message = joinVerificationMessage("name@beispiel.de")

        assertEquals(
            "Dein Konto name@beispiel.de ist noch nicht bestätigt. Wir haben dir eine E-Mail geschickt: Öffne den " +
                "Link darin, dann kannst du den Beitritt zu deiner Versammlung beantragen. Hast du sie erneut " +
                "gesendet, gilt nur der Link aus der neuesten Mail.",
            message.text,
        )
        val span = message.spanStyles.single()
        assertEquals("name@beispiel.de", message.text.substring(span.start, span.end))
    }
}
