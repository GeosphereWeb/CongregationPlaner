package de.geosphere.congregationplaner.notification.domain.model

import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import kotlin.time.Instant

/**
 * Kind of a notification (ADR-0035). It determines who may send it and, on Android, the notification channel.
 */
enum class NotificationCategory(val label: String) {
    /** Changes to the talk planning, e.g. "speaker informed"; to talk planners and helpers. */
    TALK_PLANNING("Vortragsplanung"),

    /** Free announcement to groups and roles; only with the role "send notifications". */
    ANNOUNCEMENT("Mitteilungen"),
}

/**
 * A notification to the members of a congregation from `…/congregation/{id}/notifications/{id}`.
 * Recipients are all approved members who belong to one of the [groups] or have one of the [roles].
 */
data class AppNotification(
    val category: NotificationCategory,
    val title: String,
    val body: String = "",
    val groups: Set<EventAudience> = emptySet(),
    val roles: Set<CongregationRole> = emptySet(),
) {
    companion object {
        const val MAX_TITLE_LENGTH = 100
        const val MAX_BODY_LENGTH = 500
    }
}

/** A stored notification as a recipient reads it. */
data class ReceivedNotification(
    val id: String,
    val category: NotificationCategory,
    val title: String,
    val body: String,
    val senderUid: String,
    val createdAt: Instant,
)

/** Result of a poll: the notifications to show and the new state for the next poll. */
data class NotificationCheck(val notifications: List<ReceivedNotification>, val seenUntil: Instant)

/** Domain errors when sending a notification. */
sealed class NotificationException(message: String) : Exception(message) {
    class NotAllowed : NotificationException("Du darfst diese Benachrichtigung nicht senden.")

    class Invalid : NotificationException("Die Benachrichtigung braucht einen Titel, einen kurzen Text und Empfänger.")
}
