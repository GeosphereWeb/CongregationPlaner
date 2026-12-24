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

/** Form for the oldest version that may still be used and the link to the current one. */
@Composable
internal fun AppVersionContent(state: AppVersionUiState, actions: AppVersionActions) {
    rememberUnsavedForm(state.isDirty)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        state.errorMessage?.let { ErrorBanner(it, actions.onDismissError) }
        Text("Diese App: ${state.currentVersion}", style = MaterialTheme.typography.titleMedium)
        Text(
            "Ältere Apps als die Mindestversion zeigen nur noch den Hinweis auf das Update. " +
                "Lege die neue Version für Handy und PC bereit, bevor du sie erhöhst.",
            style = MaterialTheme.typography.bodyMedium,
        )
        FormTextField("Mindestversion", state.minVersion, !state.isSaving, actions.onMinVersionChange)
        FormTextField("Download-Link", state.downloadUrl, !state.isSaving, actions.onDownloadUrlChange)
        SecondaryButton(
            "Link testen",
            actions.onTestLink,
            Modifier.fillMaxWidth(),
            enabled = state.link.isNotEmpty(),
        )
        PrimaryButton("Speichern", actions.onSave, Modifier.fillMaxWidth(), enabled = state.canSave)
    }
    state.confirmMessage?.let { message ->
        ConfirmBar(
            title = "Ältere Apps sperren?",
            message = message,
            confirmText = "Sperren",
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
        errorMessage = "Die Mindestversion darf nicht höher sein als diese App (0.7.0).",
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
        confirmMessage = "Alle Apps vor 0.7.0 werden sofort gesperrt.",
    )
    OverlayHost { AppVersionContent(state, AppVersionActions()) }
}
