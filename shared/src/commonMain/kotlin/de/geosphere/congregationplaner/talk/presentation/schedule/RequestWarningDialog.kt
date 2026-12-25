package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.runtime.Composable
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar

/** Confirmation before saving if it would delete an open speaker request ([requestReplacementWarning]). */
@Composable
internal fun RequestWarningDialog(warning: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmBar(
        title = "Anfrage löschen?",
        message = warning,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmText = "Speichern",
        isDangerous = true,
    )
}

@ThemePreviews
@Composable
private fun RequestWarningDialogPreview() = PreviewThemeWrapper {
    RequestWarningDialog(
        warning = "Die offene Anfrage bei Muster, Max wird gelöscht. Trotzdem speichern?",
        onConfirm = {},
        onDismiss = {},
    )
}
