package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate

/**
 * Marks the speaker of the slot on [date] as informed or removes the mark. Planners and talk planning helpers may do
 * this; only the field `confirmed` is changed.
 */
@Inject
class ConfirmSpeakerUseCase(
    private val repository: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, date: LocalDate, confirmed: Boolean): Result<Unit> {
        val congregation = user.congregation
        if (congregation == null || !policy.canConfirmSpeaker(user)) {
            return Result.failure(TalkScheduleException.NotAllowed())
        }
        return repository.setConfirmed(congregation, date, confirmed)
    }
}
