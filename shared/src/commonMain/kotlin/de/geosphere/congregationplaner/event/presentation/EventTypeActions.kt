package de.geosphere.congregationplaner.event.presentation

import de.geosphere.congregationplaner.event.domain.model.EventType

/** Callbacks of the maintenance UI; bundled so that the composables keep manageable signatures. */
internal data class EventTypeActions(
    val onNew: () -> Unit = {},
    val onEdit: (EventType) -> Unit = {},
    val onEditorChange: (EventTypeEditorState) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRequestDelete: (EventType) -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onCancelDelete: () -> Unit = {},
    val onAdoptBlueprint: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onDismissInfo: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
