package de.geosphere.congregationplaner.organization.presentation.selection

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Receives invitation links with which the app was started from outside (Android intent, desktop start argument)
 * until the login UI takes them over.
 */
object InviteLinkInbox {
    private val mutablePendingLink = MutableStateFlow<String?>(null)
    val pendingLink: StateFlow<String?> = mutablePendingLink.asStateFlow()

    fun deliver(link: String?) {
        if (!link.isNullOrBlank()) mutablePendingLink.value = link
    }

    fun consume() {
        mutablePendingLink.value = null
    }
}
