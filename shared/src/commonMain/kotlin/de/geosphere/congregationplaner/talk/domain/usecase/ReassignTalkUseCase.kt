package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.hasAssignment
import de.geosphere.congregationplaner.talk.domain.model.newlyAbsent
import de.geosphere.congregationplaner.talk.domain.model.reassignTalk
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * Moves talk and speaker of [from] to the slot [to]; if [to] is occupied, both slots swap their assignment (see
 * [reassignTalk]). Both slots are checked and saved together so that never only one is changed. Returns the new slots
 * ([from], [to]).
 */
@Inject
class ReassignTalkUseCase(
    private val repository: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        from: TalkSlot,
        to: TalkSlot,
        absences: List<Absence>,
    ): Result<Pair<TalkSlot, TalkSlot>> {
        val congregation = user.congregation
        val error = when {
            congregation == null || !policy.canPlanTalks(user) -> TalkScheduleException.NotAllowed()
            from.date == to.date -> TalkScheduleException.SameDay()
            !from.hasAssignment -> TalkScheduleException.NothingToReassign()
            to.talkCancelled -> TalkScheduleException.TargetCancelled()
            else -> null
        }
        if (error != null || congregation == null) return Result.failure(error ?: TalkScheduleException.NotAllowed())
        val (newFrom, newTo) = reassignTalk(from, to)
        val absent = newlyAbsent(to, newTo, absences) ?: newlyAbsent(from, newFrom, absences)
        return if (absent != null) {
            Result.failure(TalkScheduleException.PersonAbsent(absent))
        } else {
            newFrom.checked().mapCatching { checkedFrom ->
                val checkedTo = newTo.checked().getOrThrow()
                repository.saveSlots(congregation, listOf(checkedFrom, checkedTo)).getOrThrow()
                checkedFrom to checkedTo
            }
        }
    }
}
