package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.runtime.Composable
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar

/** Hinweis nach einer Anmeldung mit einem Passwort, das die Richtlinie nicht erfüllt. */
@Composable
internal fun WeakPasswordNotice(hints: List<PasswordHint>, onDismiss: () -> Unit) {
    ConfirmBar(
        title = "Dein Passwort ist nicht sicher",
        message = weakPasswordMessage(hints),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        confirmText = "Verstanden",
        dismissText = null,
    )
}

@ThemePreviews
@Composable
private fun WeakPasswordNoticePreview() = NightPreviewWrapper {
    WeakPasswordNotice(passwordHints("sonntag").filterNot(PasswordHint::met), onDismiss = {})
}
