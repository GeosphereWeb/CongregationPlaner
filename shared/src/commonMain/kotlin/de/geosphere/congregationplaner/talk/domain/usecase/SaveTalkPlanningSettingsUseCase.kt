package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first

/**
 * Saves the cut-off dates of the user's congregation; only planners may change them. Of [settings] only the cut-off
 * dates count: everything else in the document, such as the talk pauses, stays as stored.
 */
@Inject
class SaveTalkPlanningSettingsUseCase(
    private val repository: TalkPlanningSettingsRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, settings: TalkPlanningSettings): Result<TalkPlanningSettings> {
        val congregation = user.congregation
        if (congregation == null || !policy.canPlanTalks(user)) {
            return Result.failure(TalkScheduleException.NotAllowed())
        }
        return runCatching { repository.observe(congregation).first() }.mapCatching { stored ->
            val merged = stored.copy(
                speakerFreeSince = settings.speakerFreeSince,
                talkFreeSince = settings.talkFreeSince,
            )
            repository.save(congregation, merged).getOrThrow()
        }
    }
}
