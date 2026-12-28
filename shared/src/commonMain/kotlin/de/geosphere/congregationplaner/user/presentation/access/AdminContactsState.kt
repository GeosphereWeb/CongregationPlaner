package de.geosphere.congregationplaner.user.presentation.access

import de.geosphere.congregationplaner.user.domain.model.AdminContact

/** Loading state of the admins shown on the "approval pending" screen. */
sealed interface AdminContactsState {
    data object Loading : AdminContactsState

    data class Loaded(val contacts: List<AdminContact>) : AdminContactsState

    data object Failed : AdminContactsState
}

/** Admins who registered themselves have no name until an admin maintains it. */
internal fun AdminContact.displayName(unknownName: String): String = fullName.ifBlank { unknownName }
