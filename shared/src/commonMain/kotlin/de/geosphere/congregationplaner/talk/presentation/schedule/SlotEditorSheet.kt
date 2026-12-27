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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_edit_slot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.SidePage
import org.jetbrains.compose.resources.stringResource

/**
 * The slot editor on narrow screens: a page sliding in from the right (ADR-0045). While saving it cannot be closed.
 * [header] (weekday and date) stays at the top, only [content] scrolls.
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
        title = stringResource(Res.string.planning_edit_slot),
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
