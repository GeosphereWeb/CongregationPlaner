package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalTime

/**
 * Sets the time of all slots of the year to [time]; all other fields of the slots stay unchanged. Slots that already
 * have this time are not written. Returns the number of changed slots. If a write fails, the change is aborted; slots
 * already changed keep the new time.
 */
@Inject
class ChangeYearSlotTimesUseCase(
    private val repository: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, year: Int, time: LocalTime): Result<Int> {
        val congregation = user.congregation
        if (congregation == null || !policy.canPlanTalks(user)) {
            return Result.failure(TalkScheduleException.NotAllowed())
        }
        val outdated = try {
            repository.observeYear(congregation, year).first().filter { it.time != time }
        } catch (exception: CancellationException) {
            throw exception
        } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
            return Result.failure(exception)
        }
        outdated.forEach { slot ->
            repository.saveSlot(congregation, slot.copy(time = time)).onFailure { return Result.failure(it) }
        }
        return Result.success(outdated.size)
    }
}
