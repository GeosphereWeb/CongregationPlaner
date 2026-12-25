package de.geosphere.congregationplaner.notification.domain.repository

import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.notification.domain.model.AppNotification
import de.geosphere.congregationplaner.notification.domain.model.ReceivedNotification
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import kotlin.time.Instant

/** Access to the notifications of a congregation (`…/congregation/{id}/notifications/{id}`). */
interface NotificationRepository {
    /** Creates the notification with [senderUid] as sender; the server sets the time. */
    suspend fun send(congregation: CongregationRef, senderUid: String, notification: AppNotification): Result<Unit>

    /**
     * The notifications after [since] addressed to one of the [groups] or [roles], sorted by time.
     * Members may only query this way, and only with their own groups and roles (ADR-0035).
     */
    suspend fun fetchSince(
        congregation: CongregationRef,
        groups: Set<EventAudience>,
        roles: Set<CongregationRole>,
        since: Instant,
    ): Result<List<ReceivedNotification>>

    /**
     * Deletes at most `DELETE_LIMIT` notifications created before [cutoff]. Only the congregation admin may do this,
     * and
     * only for notifications older than 30 days (CP-272).
     */
    suspend fun deleteCreatedBefore(congregation: CongregationRef, cutoff: Instant): Result<Unit>
}
