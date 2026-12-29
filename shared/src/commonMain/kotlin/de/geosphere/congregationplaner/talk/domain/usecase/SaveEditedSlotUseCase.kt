package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.deferredRequestsOf
import de.geosphere.congregationplaner.talk.domain.model.newRequestId
import de.geosphere.congregationplaner.talk.domain.model.newlyAbsent
import de.geosphere.congregationplaner.talk.domain.model.replacesDeferredRequests
import de.geosphere.congregationplaner.talk.domain.model.sameSpeakerAs
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate
import kotlin.coroutines.cancellation.CancellationException

/** A slot from the editor: [edited] replaces [original] of day [from]; [requested] is the "requested" switch. */
data class SlotEdit(val from: LocalDate?, val original: TalkSlot?, val edited: TalkSlot, val requested: Boolean)

/**
 * Saves a slot edited in the editor including the request (ADR-0039) in one write: [SlotEdit.requested] is the
 * "requested" switch. A changed day moves the slot (the old day is deleted); the caller must ensure as before that no
 * other slot is on the target day.
 *
 * shortcut: if two planners edit the same slot at the same time, the last writer wins and a request can become orphaned
 * (hidden, later deleted by [ObserveOpenRequestsUseCase]). If needed, a transaction that compares the stored
 * `requestId`.
 */
@Inject
class SaveEditedSlotUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        edit: SlotEdit,
        today: LocalDate,
        absences: List<Absence>,
    ): Result<TalkSlot> {
        val congregation = user.congregation
        if (congregation == null || !policy.canPlanTalks(user)) {
            return Result.failure(TalkScheduleException.NotAllowed())
        }
        val absent = newlyAbsent(edit.original, edit.edited, absences)
        return if (absent != null) {
            Result.failure(TalkScheduleException.PersonAbsent(absent))
        } else {
            edit.edited.checked()
                .mapCatching { planSlotEdit(edit.copy(edited = it), newRequestId(), today).getOrThrow() }
                .mapCatching { (write, saved) ->
                    val settled = settledDeferrals(congregation, edit.original, saved, today)
                    repository.commit(congregation, write.copy(deleteRequestIds = write.deleteRequestIds + settled))
                        .getOrThrow()
                    saved
                }
        }
    }

    // Read only when needed. The clean-up is optional, so an error (e.g. offline) does not block saving the slot.
    private suspend fun settledDeferrals(
        congregation: CongregationRef,
        original: TalkSlot?,
        saved: TalkSlot,
        today: LocalDate,
    ): List<String> {
        if (!saved.replacesDeferredRequests(original, today)) return emptyList()
        return runCatching { saved.deferredRequestsOf(repository.loadRequests(congregation)).map { it.id } }
            .getOrElse { error -> if (error is CancellationException) throw error else emptyList() }
    }
}

/**
 * What is written when saving [SlotEdit.edited], and the saved slot:
 * - requested without an existing request or with another speaker → new request [newId] (the old one is deleted),
 * - requested with the same speaker → the request stays,
 * - not (any more) requested → the existing request is deleted (accepted or speaker removed),
 * - another day than [SlotEdit.from] → the old day is deleted.
 * A request needs a speaker and a talk that is not cancelled; "informed" applies only after the acceptance.
 */
fun planSlotEdit(edit: SlotEdit, newId: String, today: LocalDate): Result<Pair<ScheduleWrite, TalkSlot>> {
    val original = edit.original
    val edited = edit.edited
    val requested = edit.requested
    if (requested && (!edited.hasSpeaker || edited.talkCancelled)) {
        return Result.failure(TalkScheduleException.InvalidRequest())
    }
    val previousId = original?.requestId
    val keepId = previousId?.takeIf { requested && original.sameSpeakerAs(edited) }
    val requestId = keepId ?: newId.takeIf { requested }
    val saved = edited.copy(requestId = requestId, confirmed = edited.confirmed && requestId == null)
    val write = ScheduleWrite(
        saveSlots = listOf(saved),
        deleteSlotDates = listOfNotNull(edit.from?.takeIf { it != saved.date }),
        saveRequests = listOfNotNull(SpeakerRequest(newId, today).takeIf { requested && keepId == null }),
        deleteRequestIds = listOfNotNull(previousId?.takeIf { it != keepId }),
    )
    return Result.success(write to saved)
}
