package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_delete_group
import congregationplaner.shared.generated.resources.member_delete_group_title
import congregationplaner.shared.generated.resources.member_group
import congregationplaner.shared.generated.resources.member_new_group
import congregationplaner.shared.generated.resources.name
import congregationplaner.shared.generated.resources.planning_delete
import congregationplaner.shared.generated.resources.save
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.presentation.contact.ProfileField
import org.jetbrains.compose.resources.stringResource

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
        title = if (editor.group == null) {
            stringResource(Res.string.member_new_group)
        } else {
            stringResource(Res.string.member_group)
        },
        onDismiss = actions.onClose,
        enabled = !isSaving,
        errorMessage = errorMessage,
        onDismissError = actions.onDismissError,
        hasUnsavedChanges = editor.isDirty,
        actions = {
            PageCancelButton(onClick = actions.onClose, enabled = !isSaving)
            PageConfirmButton(
                stringResource(Res.string.save),
                onClick = actions.onSave,
                enabled =
                editor.canSave && !isSaving,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProfileField(editor.name, stringResource(Res.string.name), !isSaving, actions.onRename)
            if (editor.group != null) {
                DangerButton(stringResource(Res.string.member_delete_group), onClick = {
                    confirmDelete = true
                }, enabled = !isSaving)
            }
        }
    }
    if (confirmDelete && editor.group != null) {
        ConfirmBar(
            title = stringResource(Res.string.member_delete_group_title),
            message = deleteGroupMessage(editor.group, memberCount).resolve(),
            confirmText = stringResource(Res.string.planning_delete),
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
