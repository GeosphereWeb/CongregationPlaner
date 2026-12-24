package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.presentation.contact.ProfileField

/** Names a new service group, or renames and deletes an existing one with [memberCount] members. */
@Composable
internal fun ServiceGroupPage(
    editor: ServiceGroupEditorState,
    memberCount: Int,
    isSaving: Boolean,
    errorMessage: String?,
    actions: ServiceGroupActions,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    SidePage(
        title = if (editor.group == null) "Neue Dienstgruppe" else "Dienstgruppe",
        onDismiss = actions.onClose,
        enabled = !isSaving,
        errorMessage = errorMessage,
        onDismissError = actions.onDismissError,
        hasUnsavedChanges = editor.isDirty,
        actions = {
            PageCancelButton(onClick = actions.onClose, enabled = !isSaving)
            PageConfirmButton("Speichern", onClick = actions.onSave, enabled = editor.canSave && !isSaving)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProfileField(editor.name, "Name", !isSaving, actions.onRename)
            if (editor.group != null) {
                DangerButton("Dienstgruppe löschen", onClick = { confirmDelete = true }, enabled = !isSaving)
            }
        }
    }
    if (confirmDelete && editor.group != null) {
        ConfirmBar(
            title = "Dienstgruppe löschen?",
            message = deleteGroupMessage(editor.group, memberCount),
            confirmText = "Löschen",
            onConfirm = {
                confirmDelete = false
                actions.onDelete()
            },
            onDismiss = { confirmDelete = false },
            isDangerous = true,
        )
    }
}

@ThemePreviews
@Composable
private fun ServiceGroupPageNewPreview() = PreviewThemeWrapper {
    ServiceGroupPage(ServiceGroupEditorState(), 0, isSaving = false, errorMessage = null, ServiceGroupActions())
}

@ThemePreviews
@Composable
private fun ServiceGroupPageExistingPreview() = PreviewThemeWrapper {
    val group = ServiceGroup("g1", "Gruppe Nord")
    ServiceGroupPage(
        editor = ServiceGroupEditorState("Gruppe Süd", group),
        memberCount = 5,
        isSaving = false,
        errorMessage = "Eine Dienstgruppe mit diesem Namen gibt es schon.",
        actions = ServiceGroupActions(),
    )
}
