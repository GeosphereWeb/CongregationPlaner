package de.geosphere.congregationplaner.organization.presentation.selection

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.select_verification
import congregationplaner.shared.generated.resources.select_verification_to
import de.geosphere.congregationplaner.presentation.text.UiText

/** Text of the confirmation step; names the target address if known. */
internal fun verificationHint(congregationName: String, email: String?): UiText {
    val recipient = email?.trim()?.takeIf { it.isNotEmpty() }
    return if (recipient == null) {
        UiText(Res.string.select_verification, listOf(congregationName))
    } else {
        UiText(Res.string.select_verification_to, listOf(recipient, congregationName))
    }
}
