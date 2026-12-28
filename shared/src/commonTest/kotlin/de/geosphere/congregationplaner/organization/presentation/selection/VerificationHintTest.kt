package de.geosphere.congregationplaner.organization.presentation.selection

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.select_verification
import congregationplaner.shared.generated.resources.select_verification_to
import de.geosphere.congregationplaner.presentation.text.UiText
import kotlin.test.Test
import kotlin.test.assertEquals

class VerificationHintTest {
    @Test
    fun `the hint names the recipient and the congregation`() {
        assertEquals(
            UiText(Res.string.select_verification_to, listOf("max@example.com", "Musterstadt")),
            verificationHint("Musterstadt", " max@example.com "),
        )
    }

    @Test
    fun `without an address the hint leaves the recipient out`() {
        val expected = UiText(Res.string.select_verification, listOf("Musterstadt"))
        assertEquals(expected, verificationHint("Musterstadt", null))
        assertEquals(expected, verificationHint("Musterstadt", "  "))
    }
}
