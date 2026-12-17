package de.geosphere.congregationplaner.user.presentation.access

import androidx.compose.runtime.Composable
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone

/** Vor dem Beitrittsantrag: Der neue Nutzer bestätigt zuerst seine E-Mail-Adresse. */
@Composable
internal fun EmailVerificationGate(
    email: String?,
    onConfirmEmail: () -> Unit,
    onResendEmail: () -> Unit,
    onChangeCongregation: () -> Unit,
    onSignOut: () -> Unit,
) = GateContent(
    current = "E-Mail bestätigen",
    chipText = "Bestätigung ausstehend",
    chipTone = StatusTone.Gold,
    title = "E-Mail-Adresse bestätigen",
    message = joinVerificationMessage(email.orEmpty()),
    adminContacts = null,
    hint = "Keine Mail bekommen? Schau auch im Spam-Ordner nach.",
    primaryAction = "Ich habe bestätigt",
    onPrimaryAction = onConfirmEmail,
    onChangeCongregation = onChangeCongregation,
    onSignOut = onSignOut,
    secondaryAction = "E-Mail erneut senden" to onResendEmail,
)

@ThemePreviews
@Composable
private fun EmailVerificationGatePreview() = NightPhonePreview {
    EmailVerificationGate("name@beispiel.de", {}, {}, {}, {})
}
