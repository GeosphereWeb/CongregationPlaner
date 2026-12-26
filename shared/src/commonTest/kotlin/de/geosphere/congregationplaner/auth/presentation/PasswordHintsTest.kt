package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.password_digit
import congregationplaner.shared.generated.resources.password_lowercase
import congregationplaner.shared.generated.resources.password_max
import congregationplaner.shared.generated.resources.password_min
import congregationplaner.shared.generated.resources.password_min_missing
import congregationplaner.shared.generated.resources.password_special
import congregationplaner.shared.generated.resources.password_uppercase
import de.geosphere.congregationplaner.presentation.text.UiText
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
                PasswordHint(UiText(Res.string.password_min_missing, listOf(10, 7)), met = false),
                PasswordHint(UiText(Res.string.password_lowercase), met = true),
                PasswordHint(UiText(Res.string.password_uppercase), met = false),
                PasswordHint(UiText(Res.string.password_digit), met = false),
                PasswordHint(UiText(Res.string.password_special, listOf(SPECIAL_CHARACTERS)), met = false),
            ),
            passwordHints("abc"),
        )
    }

    @Test
    fun `a strong password meets every hint`() {
        val hints = passwordHints("Abcdef1!xy")
        assertEquals(UiText(Res.string.password_min, listOf(10)), hints.first().text)
        assertTrue(hints.all { it.met })
    }

    @Test
    fun `a password over the maximum shows the maximum as missing`() {
        assertEquals(
            PasswordHint(UiText(Res.string.password_max, listOf(4096)), met = false),
            passwordHints("A".repeat(4096) + "b1!").first(),
        )
    }

    private companion object {
        const val SPECIAL_CHARACTERS = "^ $ * . [ ] { } ( ) ? \" ! @ # % & / \\ , > < ' : ; | _ ~ ` -"
    }
}
