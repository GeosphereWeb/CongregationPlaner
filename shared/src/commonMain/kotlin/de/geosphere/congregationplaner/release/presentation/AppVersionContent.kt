package de.geosphere.congregationplaner.release.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.release_download_link
import congregationplaner.shared.generated.resources.release_error_too_new
import congregationplaner.shared.generated.resources.release_hint
import congregationplaner.shared.generated.resources.release_lock
import congregationplaner.shared.generated.resources.release_lock_message
import congregationplaner.shared.generated.resources.release_lock_title
import congregationplaner.shared.generated.resources.release_min_version
import congregationplaner.shared.generated.resources.release_test_link
import congregationplaner.shared.generated.resources.release_this_app
import congregationplaner.shared.generated.resources.save
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.field.FormTextField
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.OverlayHost
import de.geosphere.congregationplaner.ui.overlay.rememberUnsavedForm
import org.jetbrains.compose.resources.stringResource

/** Form for the oldest version that may still be used and the link to the current one. */
@Composable
internal fun AppVersionContent(state: AppVersionUiState, actions: AppVersionActions) {
    rememberUnsavedForm(state.isDirty)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        state.errorMessage?.let { ErrorBanner(it.resolve(), actions.onDismissError) }
        Text(
            stringResource(Res.string.release_this_app, state.currentVersion),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(Res.string.release_hint),
            style = MaterialTheme.typography.bodyMedium,
        )
        FormTextField(
            stringResource(Res.string.release_min_version),
            state.minVersion,
            !state.isSaving,
            actions.onMinVersionChange,
        )
        FormTextField(
            stringResource(Res.string.release_download_link),
            state.downloadUrl,
            !state.isSaving,
            actions.onDownloadUrlChange,
        )
        SecondaryButton(
            stringResource(Res.string.release_test_link),
            actions.onTestLink,
            Modifier.fillMaxWidth(),
            enabled = state.link.isNotEmpty(),
        )
        PrimaryButton(stringResource(Res.string.save), actions.onSave, Modifier.fillMaxWidth(), enabled = state.canSave)
    }
    state.confirmMessage?.let { message ->
        ConfirmBar(
            title = stringResource(Res.string.release_lock_title),
            message = message.resolve(),
            confirmText = stringResource(Res.string.release_lock),
            onConfirm = actions.onConfirmSave,
            onDismiss = actions.onDismissConfirm,
            isDangerous = true,
        )
    }
}

private val previewStored = ReleaseRequirement("0.6.0", "https://1drv.ms/f/beispiel")

@ThemePreviews
@Composable
private fun AppVersionSavedPreview() = PreviewThemeWrapper {
    val state = AppVersionUiState("0.7.0", previewStored, previewStored.minVersion, previewStored.downloadUrl)
    AppVersionContent(state, AppVersionActions())
}

@ThemePreviews
@Composable
private fun AppVersionErrorPreview() = PreviewThemeWrapper {
    val state = AppVersionUiState(
        currentVersion = "0.7.0",
        stored = previewStored,
        minVersion = "0.8.0",
        downloadUrl = previewStored.downloadUrl,
        errorMessage = UiText(Res.string.release_error_too_new, listOf("0.7.0")),
    )
    AppVersionContent(state, AppVersionActions())
}

@ThemePreviews
@Composable
private fun AppVersionConfirmPreview() = PreviewThemeWrapper {
    val state = AppVersionUiState(
        currentVersion = "0.7.0",
        stored = previewStored,
        minVersion = "0.7.0",
        downloadUrl = previewStored.downloadUrl,
        confirmMessage = UiText(Res.string.release_lock_message, listOf("0.7.0")),
    )
    OverlayHost { AppVersionContent(state, AppVersionActions()) }
}
