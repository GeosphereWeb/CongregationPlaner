package de.geosphere.congregationplaner.notification.presentation

import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.notification.domain.model.AppNotification
import de.geosphere.congregationplaner.notification.domain.model.NotificationCategory
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.user.domain.model.CongregationRole

/** The announcement being written. */
data class AnnouncementDraft(
    val title: String = "",
    val body: String = "",
    val groups: Set<EventAudience> = emptySet(),
    val roles: Set<CongregationRole> = emptySet(),
) {
    val hasRecipients: Boolean get() = groups.isNotEmpty() || roles.isNotEmpty()
    val isComplete: Boolean get() = title.isNotBlank() && hasRecipients

    /** Texts cut to the allowed length so that the input never accepts more than may be sent. */
    fun limited(): AnnouncementDraft = copy(
        title = title.take(AppNotification.MAX_TITLE_LENGTH),
        body = body.take(AppNotification.MAX_BODY_LENGTH),
    )

    /** "All" excludes all other recipients; whoever selects a group deselects "all". */
    fun toggled(group: EventAudience): AnnouncementDraft = when {
        group == EventAudience.ALL && group !in groups -> copy(groups = setOf(EventAudience.ALL), roles = emptySet())
        group in groups -> copy(groups = groups - group)
        else -> copy(groups = groups - EventAudience.ALL + group)
    }

    /** A role deselects "all", like a group. */
    fun toggled(role: CongregationRole): AnnouncementDraft = when (role) {
        in roles -> copy(roles = roles - role)
        else -> copy(groups = groups - EventAudience.ALL, roles = roles + role)
    }

    fun toNotification(): AppNotification =
        AppNotification(NotificationCategory.ANNOUNCEMENT, title = title, body = body, groups = groups, roles = roles)
}

data class AnnouncementUiState(
    val canSend: Boolean = false,
    val draft: AnnouncementDraft = AnnouncementDraft(),
    val isSending: Boolean = false,
    val errorMessage: UiText? = null,
    /** Confirmation after sending; disappears at the next input. */
    val sentMessage: UiText? = null,
) {
    val canSubmit: Boolean get() = canSend && !isSending && draft.isComplete
}
