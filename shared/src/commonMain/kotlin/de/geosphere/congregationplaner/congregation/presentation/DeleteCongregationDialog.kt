package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_delete_text
import congregationplaner.shared.generated.resources.cong_delete_title
import congregationplaner.shared.generated.resources.cong_deleting
import congregationplaner.shared.generated.resources.planning_delete
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import org.jetbrains.compose.resources.stringResource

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
        title = stringResource(Res.string.cong_delete_title),
        message = stringResource(Res.string.cong_delete_text, congregation.name),
        confirmText = if (isDeleting) {
            stringResource(
                Res.string.cong_deleting,
            )
        } else {
            stringResource(Res.string.planning_delete)
        },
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
