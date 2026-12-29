package de.geosphere.congregationplaner.user.presentation.absence

import de.geosphere.congregationplaner.user.domain.model.Absence
import kotlinx.datetime.LocalDate

/** Callbacks of the absence form. */
internal data class AbsenceActions(
    val onSelectPerson: (String) -> Unit = {},
    val onOpen: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onPreviousMonth: () -> Unit = {},
    val onNextMonth: () -> Unit = {},
    val onPickDay: (LocalDate) -> Unit = {},
    val onSave: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onDismissWarning: () -> Unit = {},
    val onDelete: (Absence) -> Unit = {},
)
