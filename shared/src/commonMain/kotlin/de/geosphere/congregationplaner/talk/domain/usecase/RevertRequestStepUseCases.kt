package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/** Takes CONTACTED back: the attempts with result REACHED are deleted, all others stay in the history. */
@Inject
class RevertContactedUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, request: SpeakerRequest): Result<SpeakerRequest> =
        planner(user, policy).mapCatching { congregation ->
            val reverted = request.copy(
                contactAttempts = request.contactAttempts.filterNot { it.result == ContactResult.REACHED },
            )
            repository.commit(congregation, ScheduleWrite(saveRequests = listOf(reverted))).getOrThrow()
            reverted
        }
}

/** Deletes one contact attempt entered by mistake; the others and the reminder stay. */
@Inject
class DeleteContactAttemptUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        request: SpeakerRequest,
        attempt: ContactAttempt,
    ): Result<SpeakerRequest> = planner(user, policy).mapCatching { congregation ->
        val updated = request.copy(contactAttempts = request.contactAttempts - attempt)
        repository.commit(congregation, ScheduleWrite(saveRequests = listOf(updated))).getOrThrow()
        updated
    }
}

/** Writes [request] back as it was, e.g. to undo [RevertContactedUseCase]. */
@Inject
class RestoreSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, request: SpeakerRequest): Result<Unit> =
        planner(user, policy).mapCatching { congregation ->
            repository.commit(congregation, ScheduleWrite(saveRequests = listOf(request))).getOrThrow()
        }
}

/**
 * Takes DATE_ASSIGNED back, the inverse of [AssignRequestToDateUseCase]: speaker and talk move from the slot back
 * into the request, and the slot is free again (time, event, chair and note stay). Undo assigns the day again.
 */
@Inject
class ReleaseRequestDateUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, open: OpenRequest): Result<SpeakerRequest> =
        planner(user, policy).mapCatching { congregation ->
            val slot = open.slot ?: throw TalkScheduleException.InvalidRequest()
            val undated = open.request.copy(
                talkNumber = slot.talkNumber,
                talkTitle = slot.talkTitle,
                speakerMemberId = slot.speakerMemberId,
                speakerLastName = slot.speakerLastName,
                speakerFirstName = slot.speakerFirstName,
                externalSpeakerId = slot.externalSpeakerId,
                speakerCongregation = slot.speakerCongregation,
            )
            val write = ScheduleWrite(saveSlots = listOf(slot.withoutAssignment()), saveRequests = listOf(undated))
            repository.commit(congregation, write).getOrThrow()
            undated
        }
}
