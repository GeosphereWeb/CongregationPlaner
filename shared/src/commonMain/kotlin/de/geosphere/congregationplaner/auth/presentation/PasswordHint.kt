package de.geosphere.congregationplaner.auth.presentation

import de.geosphere.congregationplaner.auth.domain.model.PasswordPolicy
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement

/** One line of the password checklist. */
data class PasswordHint(val text: String, val met: Boolean)

private val SPECIAL_CHARACTERS_HINT = "Ein Sonderzeichen: " + PasswordPolicy.NON_ALPHANUMERIC.toList().joinToString(" ")

/** The checklist for [password] in a fixed order; empty until something is typed. */
fun passwordHints(password: String): List<PasswordHint> {
    if (password.isEmpty()) return emptyList()
    val check = PasswordPolicy.check(password)
    fun met(requirement: PasswordRequirement) = requirement !in check.missing
    val length = when {
        !met(PasswordRequirement.MAX_LENGTH) ->
            PasswordHint("Höchstens ${PasswordPolicy.MAX_LENGTH} Zeichen", met = false)

        met(PasswordRequirement.MIN_LENGTH) ->
            PasswordHint("Mindestens ${PasswordPolicy.MIN_LENGTH} Zeichen", met = true)

        else -> PasswordHint(
            "Mindestens ${PasswordPolicy.MIN_LENGTH} Zeichen – noch ${check.charactersMissing}",
            met = false,
        )
    }
    return listOf(
        length,
        PasswordHint("Ein Kleinbuchstabe", met(PasswordRequirement.LOWERCASE)),
        PasswordHint("Ein Großbuchstabe", met(PasswordRequirement.UPPERCASE)),
        PasswordHint("Eine Ziffer", met(PasswordRequirement.NUMERIC)),
        PasswordHint(SPECIAL_CHARACTERS_HINT, met(PasswordRequirement.NON_ALPHANUMERIC)),
    )
}

/** Text of the notice after signing in with a weak password. */
fun weakPasswordMessage(hints: List<PasswordHint>): String =
    "Es fehlt: ${hints.joinToString { it.text }}. Ändere es unter Einstellungen › Anmeldung."
