package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AbsenceException
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.AbsencePolicy
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.coroutines.cancellation.CancellationException

sealed interface AddAbsenceOutcome {
    data class Saved(val absence: Absence) : AddAbsenceOutcome

    /** Only for admins and planners: the member is scheduled on [days]; repeat with `confirmed = true`. */
    data class NeedsConfirmation(val days: List<LocalDate>) : AddAbsenceOutcome
}

/**
 * Records a new [Absence]. A member who is already scheduled in that time cannot
 * record it themselves; admins and planners are warned and may save anyway. Nobody is removed from the schedule.
 * The check runs only here, the security rules cannot compare a date range with the schedule (ADR-0060).
 */
@Inject
class AddAbsenceUseCase(
    private val repository: AbsenceRepository,
    private val schedule: TalkScheduleRepository,
    private val policy: AbsencePolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        absence: Absence,
        today: LocalDate,
        confirmed: Boolean = false,
    ): Result<AddAbsenceOutcome> {
        val congregation = user.congregation
        return when {
            congregation == null || !policy.canEdit(user, absence.memberId) ->
                Result.failure(AbsenceException.NotAllowed())
            absence.to < absence.from || absence.to < today -> Result.failure(AbsenceException.InvalidRange())
            else -> runCatching {
                val days = scheduledDays(congregation, absence, today)
                when {
                    days.isEmpty() || (confirmed && policy.isManager(user)) ->
                        AddAbsenceOutcome.Saved(repository.add(congregation, absence).getOrThrow())
                    policy.isManager(user) -> AddAbsenceOutcome.NeedsConfirmation(days)
                    else -> throw AbsenceException.Assigned(days)
                }
            }.onFailure { if (it is CancellationException) throw it }
        }
    }

    // A failed read fails the whole call: without the schedule nobody may be recorded as absent.
    private suspend fun scheduledDays(
        congregation: CongregationRef,
        absence: Absence,
        today: LocalDate,
    ): List<LocalDate> = schedule.loadAssignmentsOf(congregation, absence.memberId)
        .map { it.date }
        .filter { it >= today && absence.covers(it) }
}

@Inject
class DeleteAbsenceUseCase(private val repository: AbsenceRepository, private val policy: AbsencePolicy) {
    suspend operator fun invoke(user: AppUser, absence: Absence): Result<Unit> {
        val congregation = user.congregation
        return if (congregation == null || !policy.canEdit(user, absence.memberId)) {
            Result.failure(AbsenceException.NotAllowed())
        } else {
            repository.delete(congregation, absence.id)
        }
    }
}

/** The current and coming absences of [memberId], the next one first. */
@Inject
class ObserveAbsencesUseCase(private val repository: AbsenceRepository, private val policy: AbsencePolicy) {
    operator fun invoke(user: AppUser, memberId: String, today: LocalDate): Flow<List<Absence>> {
        val congregation = user.congregation?.takeIf { policy.canEdit(user, memberId) } ?: return emptyFlow()
        return repository.observeOf(congregation, memberId)
            .map { absences -> absences.filter { it.to >= today }.sortedBy { it.from } }
    }
}

/** All absences of the own congregation for the planning; the caller checks the right to see the members. */
@Inject
class ObserveCongregationAbsencesUseCase(private val repository: AbsenceRepository) {
    operator fun invoke(user: AppUser): Flow<List<Absence>> =
        user.congregation?.let(repository::observeAll) ?: emptyFlow()
}
