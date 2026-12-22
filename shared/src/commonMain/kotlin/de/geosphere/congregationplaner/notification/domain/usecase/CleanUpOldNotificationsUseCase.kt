package de.geosphere.congregationplaner.notification.domain.usecase

import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Löscht die Benachrichtigungen der Versammlung, die älter als [RETENTION] sind, wenn [user] dort freigegebener
 * Versammlungs-Admin ist und nicht im Demomodus (CP-272). Für alle anderen passiert nichts.
 *
 * Die Rules prüfen die 30 Tage gegen die Serverzeit; [CUTOFF_SLACK] gleicht eine falsch gehende Uhr des Geräts aus,
 * damit die Abfrage die Rules immer erfüllt.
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
