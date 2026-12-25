package de.geosphere.congregationplaner.notification.domain.usecase

import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Deletes the notifications of the congregation that are older than [RETENTION] if [user] is an approved congregation
 * admin there and not in demo mode (CP-272). For everyone else nothing happens.
 *
 * The rules check the 30 days against server time; [CUTOFF_SLACK] compensates a wrong device clock so that the query
 * always satisfies the rules.
 */
@Inject
class CleanUpOldNotificationsUseCase(private val repository: NotificationRepository) {
    suspend operator fun invoke(user: AppUser, now: Instant): Result<Unit> {
        val congregation = user.congregation
        if (congregation == null || user.isDemo || !user.hasRole(CongregationRole.CONGREGATION_ADMIN)) {
            return Result.success(Unit)
        }
        return repository.deleteCreatedBefore(congregation, now - RETENTION - CUTOFF_SLACK)
    }

    companion object {
        val RETENTION = 30.days
        val CUTOFF_SLACK = 1.days
    }
}
