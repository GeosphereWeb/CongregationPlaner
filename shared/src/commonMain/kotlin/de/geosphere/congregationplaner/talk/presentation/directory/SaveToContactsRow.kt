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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_contact_created
import congregationplaner.shared.generated.resources.directory_contact_denied
import congregationplaner.shared.generated.resources.directory_contacts_save
import congregationplaner.shared.generated.resources.directory_contacts_saving
import congregationplaner.shared.generated.resources.ok
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import org.jetbrains.compose.resources.stringResource

/** "In Kontakte übernehmen" for the saved speaker, below it the result of the last copy. */
@Composable
internal fun SaveToContactsRow(isSaving: Boolean, message: UiText?, onSave: () -> Unit, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SecondaryButton(
            text = stringResource(
                if (isSaving) Res.string.directory_contacts_saving else Res.string.directory_contacts_save,
            ),
            onClick = onSave,
            enabled = !isSaving,
        )
        message?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(it.resolve(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.ok)) }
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
        SaveToContactsRow(isSaving = false, message = UiText(Res.string.directory_contact_created), onSave = {
        }, onDismiss = {})
        SaveToContactsRow(
            isSaving = false,
            message = UiText(Res.string.directory_contact_denied),
            onSave = {},
            onDismiss = {},
        )
    }
}
