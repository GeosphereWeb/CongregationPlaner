package de.geosphere.congregationplaner.notification.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.event.domain.model.eventGroups
import de.geosphere.congregationplaner.notification.domain.model.NotificationCategory
import de.geosphere.congregationplaner.notification.domain.model.NotificationCheck
import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
import de.geosphere.congregationplaner.organization.domain.repository.CongregationSelectionStore
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlin.time.Instant

/**
 * Fetches the notifications after [seenUntil] for the signed-in, approved member of the selected congregation
 * (ADR-0035): everything to their groups and roles, without their own reports. Own announcements stay in: this way the
 * sender sees that they arrived (CP-273). The new state is the time of the newest read notification.
 *
 * On the first call ([seenUntil] is `null`) and while nobody entitled is signed in, there is nothing and the state
 * jumps to [now]: old notifications therefore do not arrive all at once afterwards.
 */
@Inject
class CheckNewNotificationsUseCase(
    private val auth: FirebaseAuthRepository,
    private val selection: CongregationSelectionStore,
    private val users: UserRepository,
    private val repository: NotificationRepository,
) {
    suspend operator fun invoke(seenUntil: Instant?, now: Instant): Result<NotificationCheck> = runCatching {
        val uid = auth.currentUserId()
        val congregation = selection.load()?.ref
        val user = if (uid != null && congregation != null) users.observeUser(congregation, uid).first() else null
        val approvedUser = user?.takeIf { it.approved }
        if (congregation == null || approvedUser == null || seenUntil == null) {
            NotificationCheck(emptyList(), now)
        } else {
            val fetched = repository
                .fetchSince(congregation, approvedUser.profile.eventGroups(), approvedUser.roles, seenUntil)
                .getOrThrow()
            NotificationCheck(
                notifications = fetched.filter {
                    it.senderUid != approvedUser.uid || it.category == NotificationCategory.ANNOUNCEMENT
                },
                seenUntil = fetched.maxOfOrNull { it.createdAt } ?: seenUntil,
            )
        }
    }
}
