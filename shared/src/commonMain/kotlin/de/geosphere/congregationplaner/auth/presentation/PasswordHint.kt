package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.password_digit
import congregationplaner.shared.generated.resources.password_lowercase
import congregationplaner.shared.generated.resources.password_max
import congregationplaner.shared.generated.resources.password_min
import congregationplaner.shared.generated.resources.password_min_missing
import congregationplaner.shared.generated.resources.password_special
import congregationplaner.shared.generated.resources.password_uppercase
import de.geosphere.congregationplaner.auth.domain.model.PasswordPolicy
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement
import de.geosphere.congregationplaner.presentation.text.UiText

/** One line of the password checklist. */
data class PasswordHint(val text: UiText, val met: Boolean)

private val SPECIAL_CHARACTERS_HINT =
    UiText(Res.string.password_special, listOf(PasswordPolicy.NON_ALPHANUMERIC.toList().joinToString(" ")))

/** The checklist for [password] in a fixed order; empty until something is typed. */
fun passwordHints(password: String): List<PasswordHint> {
    if (password.isEmpty()) return emptyList()
    val check = PasswordPolicy.check(password)
    fun met(requirement: PasswordRequirement) = requirement !in check.missing
    val length = when {
        !met(PasswordRequirement.MAX_LENGTH) ->
            PasswordHint(UiText(Res.string.password_max, listOf(PasswordPolicy.MAX_LENGTH)), met = false)

        met(PasswordRequirement.MIN_LENGTH) ->
            PasswordHint(UiText(Res.string.password_min, listOf(PasswordPolicy.MIN_LENGTH)), met = true)

        else -> PasswordHint(
            UiText(Res.string.password_min_missing, listOf(PasswordPolicy.MIN_LENGTH, check.charactersMissing)),
            met = false,
        )
    }
    return listOf(
        length,
        PasswordHint(UiText(Res.string.password_lowercase), met(PasswordRequirement.LOWERCASE)),
        PasswordHint(UiText(Res.string.password_uppercase), met(PasswordRequirement.UPPERCASE)),
        PasswordHint(UiText(Res.string.password_digit), met(PasswordRequirement.NUMERIC)),
        PasswordHint(SPECIAL_CHARACTERS_HINT, met(PasswordRequirement.NON_ALPHANUMERIC)),
    )
}
