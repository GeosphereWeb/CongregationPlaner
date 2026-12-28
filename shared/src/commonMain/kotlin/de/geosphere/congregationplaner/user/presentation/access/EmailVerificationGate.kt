package de.geosphere.congregationplaner.user.presentation.access

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.access_confirm_email
import congregationplaner.shared.generated.resources.access_confirmation_pending
import congregationplaner.shared.generated.resources.access_join_verification
import congregationplaner.shared.generated.resources.access_spam_hint
import congregationplaner.shared.generated.resources.select_resend
import congregationplaner.shared.generated.resources.select_verified
import congregationplaner.shared.generated.resources.select_verify_title
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import org.jetbrains.compose.resources.stringResource

/** Before the join request: the new user first confirms their e-mail address. */
@Composable
internal fun EmailVerificationGate(
    email: String?,
    onConfirmEmail: () -> Unit,
    onResendEmail: () -> Unit,
    onChangeCongregation: () -> Unit,
    onSignOut: () -> Unit,
) = GateContent(
    current = stringResource(Res.string.access_confirm_email),
    chipText = stringResource(Res.string.access_confirmation_pending),
    chipTone = StatusTone.Gold,
    title = stringResource(Res.string.select_verify_title),
    message = accountMessage(stringResource(Res.string.access_join_verification, email.orEmpty()), email.orEmpty()),
    adminContacts = null,
    hint = stringResource(Res.string.access_spam_hint),
    primaryAction = stringResource(Res.string.select_verified),
    onPrimaryAction = onConfirmEmail,
    onChangeCongregation = onChangeCongregation,
    onSignOut = onSignOut,
    secondaryAction = stringResource(Res.string.select_resend) to onResendEmail,
)

@ThemePreviews
@Composable
private fun EmailVerificationGatePreview() = NightPhonePreview {
    EmailVerificationGate("name@beispiel.de", {}, {}, {}, {})
}
