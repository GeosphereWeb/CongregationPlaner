package de.geosphere.congregationplaner.user.presentation.access

import de.geosphere.congregationplaner.user.domain.model.AdminContact

/** Loading state of the admins shown on the "approval pending" screen. */
sealed interface AdminContactsState {
    data object Loading : AdminContactsState

    data class Loaded(val contacts: List<AdminContact>) : AdminContactsState

    data object Failed : AdminContactsState
}

internal const val NO_ADMIN_TEXT = "kein Admin vorhanden"
internal const val UNKNOWN_NAME_TEXT = "Name nicht hinterlegt"

/** Admins who registered themselves have no name until an admin maintains it. */
internal fun AdminContact.displayName(): String = fullName.ifBlank { UNKNOWN_NAME_TEXT }
