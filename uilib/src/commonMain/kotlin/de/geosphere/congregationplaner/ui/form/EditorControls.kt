package de.geosphere.congregationplaner.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ui_discard
import congregationplaner.uilib.generated.resources.ui_remove
import congregationplaner.uilib.generated.resources.ui_save
import congregationplaner.uilib.generated.resources.ui_saving
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.card.FieldCard
import de.geosphere.congregationplaner.ui.field.AppSwitch
import org.jetbrains.compose.resources.stringResource

private val COMPACT_WIDTH = 600.dp
private val BUTTON_HEIGHT = 48.dp

@Composable
fun SwitchRow(label: String, checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        AppSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/** "Change"/"choose" and, if something is selected, "remove" on the right in a [FieldCard]. */
@Composable
fun FieldActions(changeLabel: String, enabled: Boolean, onChange: () -> Unit, onRemove: (() -> Unit)?) {
    Column(horizontalAlignment = Alignment.End) {
        SecondaryButton(changeLabel, onChange, enabled = enabled, outlined = false)
        if (onRemove != null) TextButton(onClick = onRemove) { Text(stringResource(Res.string.ui_remove)) }
    }
}

/** Delete of a saved entry in the content of the detail page: red, full width (save is fixed at the bottom). */
@Composable
fun DeleteEntryButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    DangerButton(text, onClick, Modifier.fillMaxWidth(), enabled, BUTTON_HEIGHT)
}

/**
 * Fixed button bar at the bottom of a detail page: [discardText] and save side by side in half width so that both are
 * within thumb reach. Delete does not belong here but stays in the content.
 */
@Composable
@Suppress("LongParameterList")
fun EditorBottomBar(
    isSaving: Boolean,
    saveEnabled: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    discardText: String = stringResource(Res.string.ui_discard),
    discardEnabled: Boolean = !isSaving,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton(discardText, onDiscard, Modifier.weight(1f), discardEnabled, height = BUTTON_HEIGHT)
        PrimaryButton(
            if (isSaving) stringResource(Res.string.ui_saving) else stringResource(Res.string.ui_save),
            onSave,
            Modifier.weight(1f),
            saveEnabled && !isSaving,
            BUTTON_HEIGHT,
        )
    }
}

@ThemePreviews
@Composable
private fun EditorControlsPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SwitchRow(label = "Informiert", checked = true) {}
        SwitchRow(label = "Vortrag entfällt", checked = false, enabled = false) {}
        FieldActions(changeLabel = "Ändern", enabled = true, onChange = {}, onRemove = {})
        DeleteEntryButton("Löschen", onClick = {})
        EditorBottomBar(isSaving = false, saveEnabled = true, onSave = {}, onDiscard = {})
    }
}
