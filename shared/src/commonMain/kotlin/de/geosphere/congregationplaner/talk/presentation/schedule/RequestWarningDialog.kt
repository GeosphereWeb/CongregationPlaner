package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_delete_request_question
import congregationplaner.shared.generated.resources.save
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import org.jetbrains.compose.resources.stringResource

/** Confirmation before saving if it would delete an open speaker request ([requestReplacementWarning]). */
@Composable
internal fun RequestWarningDialog(warning: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmBar(
        title = stringResource(Res.string.planning_delete_request_question),
        message = warning,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmText = stringResource(Res.string.save),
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
