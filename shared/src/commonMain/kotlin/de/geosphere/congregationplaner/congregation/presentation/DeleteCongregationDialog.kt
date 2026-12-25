package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.runtime.Composable
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar

/** Confirmation before deleting; it is locked while saving or deleting. */
@Composable
internal fun DeleteCongregationDialog(
    congregation: CongregationMetadata,
    isDeleting: Boolean,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmBar(
        title = "Versammlung löschen?",
        message = "„${congregation.name}“ wird dauerhaft gelöscht.",
        confirmText = if (isDeleting) "Löscht …" else "Löschen",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDangerous = true,
        enabled = enabled,
    )
}

@ThemePreviews
@Composable
private fun DeleteCongregationDialogPreview() = PreviewThemeWrapper {
    DeleteCongregationDialog(previewCongregations.first(), isDeleting = false, enabled = true, onConfirm = {
    }, onDismiss = {})
}
