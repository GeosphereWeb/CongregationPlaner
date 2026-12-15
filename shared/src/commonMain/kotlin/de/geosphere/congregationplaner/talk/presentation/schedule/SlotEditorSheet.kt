package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.SidePage

/**
 * Der Termin-Editor auf schmalen Bildschirmen: eine Seite, die von rechts hereinfährt (ADR-0045). Während des
 * Speicherns lässt sie sich nicht schließen. [header] (Wochentag und Datum) bleibt oben stehen, nur [content] scrollt.
 */
@Composable
internal fun SlotEditorSheet(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    header: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    SidePage(
        title = "Termin bearbeiten",
        onDismiss = onDismiss,
        enabled = !isSaving,
        errorMessage = errorMessage,
        onDismissError = onDismissError,
        actions = { bottomBar() },
    ) {
        header()
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@ThemePreviews
@Composable
private fun SlotEditorSheetPreview() = PreviewThemeWrapper {
    SlotEditorSheet(isSaving = false, onDismiss = {}, header = { Text("SONNTAG") }) {
        repeat(30) { Text("Feld $it") }
    }
}
