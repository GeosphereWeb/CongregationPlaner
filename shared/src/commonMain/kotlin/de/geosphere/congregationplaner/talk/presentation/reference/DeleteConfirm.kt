package de.geosphere.congregationplaner.talk.presentation.reference

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_delete
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DeleteConfirm(
    title: String,
    message: String,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmBar(
        title = title,
        message = message,
        confirmText = stringResource(Res.string.planning_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDangerous = true,
        enabled = enabled,
    )
}

@ThemePreviews
@Composable
private fun DeleteConfirmPreview() = PreviewThemeWrapper {
    DeleteConfirm("Vortrag löschen?", "„1 – Beispiel“ wird dauerhaft gelöscht.", enabled = true, onConfirm = {
    }, onDismiss = {})
}
