package de.geosphere.congregationplaner.auth.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PasswordHintsTest {
    @Test
    fun `an empty password shows no hints`() {
        assertTrue(passwordHints("").isEmpty())
    }

    @Test
    fun `a short password lists every rule and how many characters are missing`() {
        assertEquals(
            listOf(
                PasswordHint("Mindestens 10 Zeichen – noch 7", met = false),
                PasswordHint("Ein Kleinbuchstabe", met = true),
                PasswordHint("Ein Großbuchstabe", met = false),
                PasswordHint("Eine Ziffer", met = false),
                PasswordHint(SPECIAL_HINT, met = false),
            ),
            passwordHints("abc"),
        )
    }

    @Test
    fun `a strong password meets every hint`() {
        val hints = passwordHints("Abcdef1!xy")
        assertEquals("Mindestens 10 Zeichen", hints.first().text)
        assertTrue(hints.all { it.met })
    }

    @Test
    fun `a password over the maximum shows the maximum as missing`() {
        assertEquals(
            PasswordHint("Höchstens 4096 Zeichen", met = false),
            passwordHints("A".repeat(4096) + "b1!").first(),
        )
    }

    private companion object {
        const val SPECIAL_HINT = "Ein Sonderzeichen: ^ $ * . [ ] { } ( ) ? \" ! @ # % & / \\ , > < ' : ; | _ ~ ` -"
    }

    @Test
    fun `the weak password message names the missing rules and where to change it`() {
        val hints = listOf(PasswordHint("Ein Großbuchstabe", met = false), PasswordHint("Eine Ziffer", met = false))

        assertEquals(
            "Es fehlt: Ein Großbuchstabe, Eine Ziffer. Ändere es unter Einstellungen › Anmeldung.",
            weakPasswordMessage(hints),
        )
    }
}
