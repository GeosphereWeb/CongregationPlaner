package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.understood
import congregationplaner.shared.generated.resources.weak_password_message
import congregationplaner.shared.generated.resources.weak_password_title
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import org.jetbrains.compose.resources.stringResource

/** Text of the notice after signing in with a weak password. */
@Composable
private fun weakPasswordMessage(hints: List<PasswordHint>): String = stringResource(
    Res.string.weak_password_message,
    hints.map { it.text.resolve() }.joinToString(),
)

/** Notice after signing in with a password that does not meet the policy. */
@Composable
internal fun WeakPasswordNotice(hints: List<PasswordHint>, onDismiss: () -> Unit) {
    ConfirmBar(
        title = stringResource(Res.string.weak_password_title),
        message = weakPasswordMessage(hints),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        confirmText = stringResource(Res.string.understood),
        dismissText = null,
    )
}

@ThemePreviews
@Composable
private fun WeakPasswordNoticePreview() = NightPreviewWrapper {
    WeakPasswordNotice(passwordHints("sonntag").filterNot(PasswordHint::met), onDismiss = {})
}
