package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate
import kotlin.coroutines.cancellation.CancellationException

/**
 * Sets the request aside for later (CP-303). A day on it becomes free in the same batch and speaker and talk move back
 * into the request. Only a reminder after [today] is kept, otherwise it would fire immediately.
 */
@Inject
class DeferSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        open: OpenRequest,
        remindOn: LocalDate?,
        note: String,
        today: LocalDate,
    ): Result<SpeakerRequest> = planner(user, policy).mapCatching { congregation ->
        val cleaned = note.trim().ifEmpty { null }
        if ((cleaned?.length ?: 0) > SpeakerRequest.MAX_NOTE_LENGTH) throw TalkScheduleException.InvalidNote()
        val slot = open.slot
        val deferred = (slot?.let(open.request::withSpeakerAndTalkOf) ?: open.request).copy(
            note = cleaned,
            remindOn = remindOn?.takeIf { it > today },
            deferredOn = today,
        )
        val write = ScheduleWrite(
            saveSlots = listOfNotNull(slot?.withoutAssignment()),
            saveRequests = listOf(deferred),
        )
        repository.commit(congregation, write).getOrThrow()
        deferred
    }
}

/** Takes a request set aside back into the open ones; its reminder is cleared. */
@Inject
class ResumeSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, request: SpeakerRequest): Result<SpeakerRequest> =
        planner(user, policy).mapCatching { congregation ->
            val resumed = request.copy(deferredOn = null, remindOn = null)
            repository.commit(congregation, ScheduleWrite(saveRequests = listOf(resumed))).getOrThrow()
            resumed
        }
}

/**
 * The requests set aside, read once for the hint in the slot editor; only for planners. The hint is optional, so any
 * error (e.g. offline) gives an empty list.
 */
@Inject
class LoadDeferredRequestsUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser): List<SpeakerRequest> = planner(user, policy)
        .mapCatching { congregation -> repository.loadRequests(congregation).filter { it.deferredOn != null } }
        .getOrElse { error -> if (error is CancellationException) throw error else emptyList() }
}
