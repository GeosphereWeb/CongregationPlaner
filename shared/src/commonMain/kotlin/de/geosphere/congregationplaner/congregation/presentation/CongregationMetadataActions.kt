package de.geosphere.congregationplaner.congregation.presentation

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata

/** Callbacks of the congregation data; bundled so that the composables keep manageable signatures. */
data class CongregationMetadataActions(
    val onCreate: () -> Unit = {},
    val onSelect: (CongregationMetadata) -> Unit = {},
    val onUpdate: (CongregationMetadata) -> Unit = {},
    val onSave: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onDiscard: () -> Unit = {},
    val onDelete: (CongregationMetadata) -> Unit = {},
)
