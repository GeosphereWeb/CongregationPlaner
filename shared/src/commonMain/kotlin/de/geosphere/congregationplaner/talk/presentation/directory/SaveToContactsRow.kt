package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton

/** „In Kontakte übernehmen“ für den gespeicherten Redner, darunter das Ergebnis der letzten Übernahme. */
@Composable
internal fun SaveToContactsRow(isSaving: Boolean, message: String?, onSave: () -> Unit, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SecondaryButton(
            text = if (isSaving) "Wird übernommen …" else "In Kontakte übernehmen",
            onClick = onSave,
            enabled = !isSaving,
        )
        message?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("OK") }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SaveToContactsRowPreview() = PreviewThemeWrapper {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SaveToContactsRow(isSaving = false, message = null, onSave = {}, onDismiss = {})
        SaveToContactsRow(isSaving = true, message = null, onSave = {}, onDismiss = {})
        SaveToContactsRow(isSaving = false, message = "Kontakt angelegt", onSave = {}, onDismiss = {})
        SaveToContactsRow(
            isSaving = false,
            message = "Ohne die Berechtigung „Kontakte“ kann die App keine Kontakte anlegen.",
            onSave = {},
            onDismiss = {},
        )
    }
}
