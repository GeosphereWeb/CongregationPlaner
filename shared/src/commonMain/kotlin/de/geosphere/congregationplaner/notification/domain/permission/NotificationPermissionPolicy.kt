package de.geosphere.congregationplaner.notification.domain.permission

import de.geosphere.congregationplaner.notification.domain.model.NotificationCategory
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * Who may send which kind of notification (ADR-0035). The permission applies per category so that individual members
 * can later be limited to certain categories.
 * Note: the binding enforcement happens additionally in the Firestore security rules.
 */
@Inject
class NotificationPermissionPolicy(private val talkPolicy: TalkSchedulePermissionPolicy) {
    fun canSend(user: AppUser, category: NotificationCategory): Boolean = when (category) {
        // Whoever may change "informed" reports the change.
        NotificationCategory.TALK_PLANNING -> talkPolicy.canConfirmSpeaker(user)
        NotificationCategory.ANNOUNCEMENT -> user.hasRole(CongregationRole.NOTIFICATION_SENDER)
    }
}
