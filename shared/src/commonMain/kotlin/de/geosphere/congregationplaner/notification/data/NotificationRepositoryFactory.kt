package de.geosphere.congregationplaner.notification.data

import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.notification.domain.model.AppNotification
import de.geosphere.congregationplaner.notification.domain.model.NotificationCategory
import de.geosphere.congregationplaner.notification.domain.model.ReceivedNotification
import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import kotlin.time.Instant

expect fun createNotificationRepository(): NotificationRepository

internal const val NOTIFICATIONS_SUBCOLLECTION = "notifications"
internal const val AUDIENCE_FIELD = "audience"
internal const val CREATED_AT_FIELD = "createdAt"

/** At most this many notifications per query; the device cannot sensibly show more at once anyway. */
internal const val FETCH_LIMIT = 20L

/** At most this many old notifications are deleted per call; the rest follows at the next start (CP-272). */
internal const val DELETE_LIMIT = 200L

internal val CongregationRef.notificationsPath: String get() = "$documentPath/$NOTIFICATIONS_SUBCOLLECTION"

/**
 * The field `audience`: groups and roles in one list so that members find everything addressed to them with a single
 * `array-contains-any` query. The names of groups and roles do not overlap; the fixed order stores equal
 * notifications equally.
 */
internal fun audienceValues(groups: Set<EventAudience>, roles: Set<CongregationRole>): List<String> =
    groups.sortedBy { it.ordinal }.map { it.name } + roles.sortedBy { it.ordinal }.map { it.name }

/** The fields the app writes; each platform adds `createdAt` as server time. */
internal fun AppNotification.fieldValues(senderUid: String): Map<String, Any> = mapOf(
    "category" to category.name,
    "title" to title,
    "body" to body,
    AUDIENCE_FIELD to audienceValues(groups, roles),
    "senderUid" to senderUid,
)

/**
 * Builds a read notification from the text fields that [field] returns; without a known category or time it is
 * skipped.
 */
internal fun receivedNotificationOf(
    id: String,
    createdAt: Instant?,
    field: (String) -> String?,
): ReceivedNotification? {
    val category = NotificationCategory.entries.firstOrNull { it.name == field("category") }
    if (category == null || createdAt == null) return null
    return ReceivedNotification(
        id = id,
        category = category,
        title = field("title").orEmpty(),
        body = field("body").orEmpty(),
        senderUid = field("senderUid").orEmpty(),
        createdAt = createdAt,
    )
}

fun unavailableNotificationRepository(platform: String): NotificationRepository = object : NotificationRepository {
    private fun <T> unavailable(): Result<T> =
        Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

    override suspend fun send(
        congregation: CongregationRef,
        senderUid: String,
        notification: AppNotification,
    ): Result<Unit> = unavailable()

    override suspend fun fetchSince(
        congregation: CongregationRef,
        groups: Set<EventAudience>,
        roles: Set<CongregationRole>,
        since: Instant,
    ): Result<List<ReceivedNotification>> = unavailable()

    override suspend fun deleteCreatedBefore(congregation: CongregationRef, cutoff: Instant): Result<Unit> =
        unavailable()
}
