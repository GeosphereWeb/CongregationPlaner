package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.hasAssignment
import de.geosphere.congregationplaner.talk.domain.model.newRequestId
import de.geosphere.congregationplaner.talk.domain.model.openRequestsOf
import de.geosphere.congregationplaner.talk.domain.model.orphanRequestIds
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/** Die offenen Anfragen und alle Termine, aus denselben Abfragen (die Termine braucht „Tag zuweisen“). */
data class RequestOverview(val open: List<OpenRequest> = emptyList(), val slots: List<TalkSlot> = emptyList())

/**
 * Die offenen Anfragen für die Übersicht; Planer und Helfer sehen sie, alle anderen nichts. Die Termine werden nur
 * einmal abgefragt und mitgeliefert, denn jede Abfrage liest auf dem Desktop die ganze Sammlung (CP-189).
 *
 * Beim ersten Stand löscht ein Planer verwaiste Anfragen ([orphanRequestIds]); ein Fehler dabei bleibt folgenlos, der
 * nächste Aufruf versucht es erneut.
 * shortcut: schreibt ein anderer Planer genau zwischen den beiden ersten Abfragen „Tag zuweisen“, kann dessen Anfrage
 * als verwaist gelten und gelöscht werden; bei Bedarf in einer Transaktion gegen den Termin prüfen.
 */
@Inject
class ObserveOpenRequestsUseCase(
    private val requests: SpeakerRequestRepository,
    private val schedule: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    operator fun invoke(user: AppUser, today: LocalDate): Flow<RequestOverview> {
        val congregation = user.congregation
        if (congregation == null || !policy.canViewTalkPlanning(user)) return flowOf(RequestOverview())
        var cleanUp = policy.canPlanTalks(user)
        return combine(requests.observeRequests(congregation), schedule.observeAll(congregation)) { open, slots ->
            if (cleanUp) {
                cleanUp = false
                val orphans = orphanRequestIds(open, slots, today)
                if (orphans.isNotEmpty()) requests.commit(congregation, ScheduleWrite(deleteRequestIds = orphans))
            }
            RequestOverview(openRequestsOf(open, slots, today), slots)
        }
    }
}

/** Legt eine Anfrage ohne Tag an oder ändert sie; eine leere ID bekommt eine neue ID und [today] als Anlagetag. */
@Inject
class SaveSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, request: SpeakerRequest, today: LocalDate): Result<SpeakerRequest> =
        planner(user, policy).mapCatching { congregation ->
            if (!request.hasSpeaker) throw TalkScheduleException.InvalidSpeaker()
            val fields = request.asSlotFields.checked().getOrThrow()
            val note = request.note?.trim()?.ifEmpty { null }
            if ((note?.length ?: 0) > SpeakerRequest.MAX_NOTE_LENGTH) throw TalkScheduleException.InvalidNote()
            val saved = request.copy(
                id = request.id.ifBlank { newRequestId() },
                createdOn = if (request.id.isBlank()) today else request.createdOn,
                note = note,
                speakerLastName = fields.speakerLastName,
                speakerFirstName = fields.speakerFirstName,
                speakerCongregation = fields.speakerCongregation,
                talkTitle = fields.talkTitle,
            )
            repository.commit(congregation, ScheduleWrite(saveRequests = listOf(saved))).getOrThrow()
            saved
        }
}

/**
 * Appends a contact attempt to the request (note trimmed, at most [SpeakerRequest.MAX_ATTEMPTS]), sets the reminder to
 * [remindOn] (`null` clears it) and returns the saved request.
 */
@Inject
class AddContactAttemptUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        request: SpeakerRequest,
        attempt: ContactAttempt,
        remindOn: LocalDate?,
    ): Result<SpeakerRequest> = planner(user, policy).mapCatching { congregation ->
        val cleaned = attempt.copy(note = attempt.note?.trim()?.ifEmpty { null })
        if ((cleaned.note?.length ?: 0) > SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH ||
            request.contactAttempts.size >= SpeakerRequest.MAX_ATTEMPTS
        ) {
            throw TalkScheduleException.InvalidContactAttempt()
        }
        val updated = request.copy(contactAttempts = request.contactAttempts + cleaned, remindOn = remindOn)
        repository.commit(congregation, ScheduleWrite(saveRequests = listOf(updated))).getOrThrow()
        updated
    }
}

/** Der Redner hat zugesagt: der Termin verliert den Verweis, die Anfrage wird gelöscht. Nur für Anfragen mit Tag. */
@Inject
class AcceptSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, open: OpenRequest): Result<Unit> =
        planner(user, policy).mapCatching { congregation ->
            val slot = open.slot ?: throw TalkScheduleException.InvalidRequest()
            val write = ScheduleWrite(
                saveSlots = listOf(slot.copy(requestId = null)),
                deleteRequestIds = listOf(open.request.id),
            )
            repository.commit(congregation, write).getOrThrow()
        }
}

/**
 * Undoes an accept: the request comes back and the slot points to it again. Only while the slot [current] is exactly
 * as accepting left it; otherwise [TalkScheduleException.SlotChanged].
 */
@Inject
class UndoAcceptSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, accepted: OpenRequest, current: TalkSlot?): Result<Unit> =
        planner(user, policy).mapCatching { congregation ->
            val slot = accepted.slot
            if (slot == null || current != slot.copy(requestId = null)) throw TalkScheduleException.SlotChanged()
            repository.commit(
                congregation,
                ScheduleWrite(saveSlots = listOf(slot), saveRequests = listOf(accepted.request)),
            )
                .getOrThrow()
        }
}

/**
 * Der Redner hat abgesagt: mit Tag werden Vortrag, Redner und Verweis am Termin geleert (Uhrzeit, Ereignis, Vorsitz und
 * Notiz bleiben), und die Anfrage wird gelöscht; ohne Tag wird nur die Anfrage gelöscht.
 */
@Inject
class DeclineSpeakerRequestUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, open: OpenRequest): Result<Unit> =
        planner(user, policy).mapCatching { congregation ->
            val write = ScheduleWrite(
                saveSlots = listOfNotNull(open.slot?.withoutAssignment()),
                deleteRequestIds = listOf(open.request.id),
            )
            repository.commit(congregation, write).getOrThrow()
        }
}

/**
 * Legt eine Anfrage ohne Tag auf den Termin [target]: Redner und Vortrag wandern in den Termin, der auf die Anfrage
 * verweist; Notiz und Kontaktversuche bleiben in der Anfrage. Das Ergebnis ist der angefragte Termin.
 */
@Inject
class AssignRequestToDateUseCase(
    private val repository: SpeakerRequestRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, request: SpeakerRequest, target: TalkSlot): Result<TalkSlot> =
        planner(user, policy).mapCatching { congregation ->
            when {
                target.hasAssignment -> throw TalkScheduleException.TargetTaken()
                target.talkCancelled -> throw TalkScheduleException.TargetCancelled()
            }
            val slot = target.copy(
                talkNumber = request.talkNumber,
                talkTitle = request.talkTitle,
                speakerMemberId = request.speakerMemberId,
                speakerLastName = request.speakerLastName,
                speakerFirstName = request.speakerFirstName,
                externalSpeakerId = request.externalSpeakerId,
                speakerCongregation = request.speakerCongregation,
                confirmed = false,
                requestId = request.id,
            )
            val dated = SpeakerRequest(
                request.id,
                request.createdOn,
                request.note,
                request.contactAttempts,
                remindOn = request.remindOn,
            )
            repository.commit(congregation, ScheduleWrite(saveSlots = listOf(slot), saveRequests = listOf(dated)))
                .getOrThrow()
            slot
        }
}

internal fun planner(user: AppUser, policy: TalkSchedulePermissionPolicy): Result<CongregationRef> {
    val congregation = user.congregation
    return if (congregation == null || !policy.canPlanTalks(user)) {
        Result.failure(TalkScheduleException.NotAllowed())
    } else {
        Result.success(congregation)
    }
}

internal fun TalkSlot.withoutAssignment(): TalkSlot = copy(
    talkNumber = null,
    talkTitle = null,
    speakerMemberId = null,
    speakerLastName = null,
    speakerFirstName = null,
    externalSpeakerId = null,
    speakerCongregation = null,
    confirmed = false,
    requestId = null,
)
