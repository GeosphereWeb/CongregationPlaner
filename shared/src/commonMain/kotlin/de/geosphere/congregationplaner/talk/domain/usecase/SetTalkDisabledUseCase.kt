package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first

/**
 * Schaltet einen Vortrag für die Versammlung des Nutzers ab oder wieder ein; nur Planer dürfen das. Liest die
 * gespeicherten Einstellungen frisch, damit gleichzeitig geänderte Stichtage erhalten bleiben.
 */
@Inject
class SetTalkDisabledUseCase(
    private val repository: TalkPlanningSettingsRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, number: Int, disabled: Boolean): Result<TalkPlanningSettings> {
        val congregation = user.congregation
        return when {
            congregation == null || !policy.canPlanTalks(user) -> Result.failure(TalkScheduleException.NotAllowed())
            number !in 1..Talk.MAX_NUMBER ->
                Result.failure(IllegalArgumentException("Talk number $number is out of range"))
            else -> toggle(congregation, number, disabled)
        }
    }

    private suspend fun toggle(congregation: CongregationRef, number: Int, disabled: Boolean) =
        runCatching { repository.observe(congregation).first() }.mapCatching { stored ->
            val talks = if (disabled) stored.disabledTalks + number else stored.disabledTalks - number
            repository.save(congregation, stored.copy(disabledTalks = talks)).getOrThrow()
        }
}
