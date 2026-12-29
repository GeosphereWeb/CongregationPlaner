package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlin.random.Random

/** How the planner tried to reach the speaker. */
enum class ContactKind {
    CALL,
    EMAIL,
    WHATSAPP,
    IN_PERSON,
}

/** What the contact attempt came to; only [REACHED] ticks off CONTACTED. */
enum class ContactResult {
    REACHED,
    NOT_REACHED,
    MESSAGE_SENT,
    CALLS_BACK,
}

/** One contact attempt of a request, e.g. call on 12.11., not reached. */
data class ContactAttempt(
    val date: LocalDate,
    val kind: ContactKind,
    val result: ContactResult,
    val note: String? = null,
)

/**
 * An open request to a speaker from `…/congregation/{id}/talkRequests/{id}` (ADR-0039). Only planners and helpers
 * read it, which is why note and contact attempts are here and not on the slot.
 *
 * If a slot refers to the request via [TalkSlot.requestId], it is "with day"; speaker and talk are then on the slot.
 * Without a referring slot it is "without day" and carries speaker and talk itself (same form as on the slot).
 */
data class SpeakerRequest(
    val id: String,
    val createdOn: LocalDate,
    val note: String? = null,
    val contactAttempts: List<ContactAttempt> = emptyList(),
    val speakerMemberId: String? = null,
    val speakerLastName: String? = null,
    val speakerFirstName: String? = null,
    val externalSpeakerId: String? = null,
    val speakerCongregation: String? = null,
    val talkNumber: Int? = null,
    val talkTitle: String? = null,
    /** From this day on the talk planner is reminded to follow up; `null` = no reminder. */
    val remindOn: LocalDate? = null,
    /** Set aside for later on this day (CP-303); `null` = open. */
    val deferredOn: LocalDate? = null,
) {
    /** The earliest attempt that reached the speaker. */
    val reachedAttempt: ContactAttempt?
        get() = contactAttempts.filter { it.result == ContactResult.REACHED }.minByOrNull { it.date }

    fun reminderDue(today: LocalDate): Boolean = remindOn != null && remindOn <= today

    /** The last contact attempt, without attempts the day of the request. */
    val lastContact: LocalDate get() = contactAttempts.maxOfOrNull { it.date } ?: createdOn

    val hasSpeaker: Boolean get() = speakerMemberId != null || externalSpeakerId != null || speakerLastName != null

    /** The fields as a slot so that display and rules stay the same as there. */
    internal val asSlotFields: TalkSlot
        get() = TalkSlot(
            date = createdOn,
            time = LocalTime(0, 0),
            talkNumber = talkNumber,
            talkTitle = talkTitle,
            speakerMemberId = speakerMemberId,
            speakerLastName = speakerLastName,
            speakerFirstName = speakerFirstName,
            externalSpeakerId = externalSpeakerId,
            speakerCongregation = speakerCongregation,
        )

    val speakerDisplayName: String? get() = asSlotFields.speakerDisplayName

    /** The request as it looks once a day is assigned: speaker and talk are on the slot, the deferral ends. */
    fun dated(): SpeakerRequest = SpeakerRequest(
        id,
        createdOn,
        note,
        contactAttempts,
        remindOn = remindOn.takeIf { deferredOn == null },
    )

    /** The request without a day again, with speaker and talk taken from [slot]. */
    fun withSpeakerAndTalkOf(slot: TalkSlot): SpeakerRequest = copy(
        talkNumber = slot.talkNumber,
        talkTitle = slot.talkTitle,
        speakerMemberId = slot.speakerMemberId,
        speakerLastName = slot.speakerLastName,
        speakerFirstName = slot.speakerFirstName,
        externalSpeakerId = slot.externalSpeakerId,
        speakerCongregation = slot.speakerCongregation,
    )

    companion object {
        const val MAX_NOTE_LENGTH = 500
        const val MAX_ATTEMPT_NOTE_LENGTH = 200
        const val MAX_ATTEMPTS = 20
        const val FOLLOW_UP_DAYS = 7
    }
}

/** A request for the overview: with the slot that refers to it (`null` = day open). */
data class OpenRequest(
    val request: SpeakerRequest,
    val slot: TalkSlot?,
    val needsFollowUp: Boolean,
    val datePassed: Boolean,
    /** "Erinnern am" is today or past. */
    val reminderDue: Boolean = false,
) {
    val isDeferred: Boolean get() = slot == null && request.deferredOn != null

    val speakerDisplayName: String? get() = slot?.speakerDisplayName ?: request.speakerDisplayName

    val talkLabel: String? get() = (slot ?: request.asSlotFields).talkLabel()
}

/**
 * The open requests from [requests] with their slot from [slots], the oldest last contact first, ties by day (day open
 * last). A request without slot and without speaker (orphaned) is dropped.
 */
fun openRequestsOf(requests: List<SpeakerRequest>, slots: List<TalkSlot>, today: LocalDate): List<OpenRequest> {
    val slotByRequest = slots.filter { it.requestId != null }.associateBy { it.requestId }
    val followUpBefore = today.minus(DatePeriod(days = SpeakerRequest.FOLLOW_UP_DAYS))
    return requests.mapNotNull { request ->
        val slot = slotByRequest[request.id]
        if (slot == null && !request.hasSpeaker) {
            null
        } else {
            OpenRequest(
                request = request,
                slot = slot,
                needsFollowUp = request.deferredOn == null && request.lastContact < followUpBefore,
                datePassed = slot != null && slot.date < today,
                reminderDue = request.reminderDue(today),
            )
        }
    }.sortedWith(compareBy<OpenRequest> { it.request.lastContact }.thenBy(nullsLast()) { it.slot?.date })
}

/**
 * The IDs of the orphaned requests in [requests] (no slot from [slots] refers to them, no speaker) that may be deleted.
 * Created before [today], because a new request and its slot arrive via two queries.
 */
fun orphanRequestIds(requests: List<SpeakerRequest>, slots: List<TalkSlot>, today: LocalDate): List<String> {
    val referenced = slots.mapNotNullTo(HashSet()) { it.requestId }
    return requests.filter { it.createdOn < today && it.id !in referenced && !it.hasSpeaker }.map { it.id }
}

/** The days a request without day can be put on: from [today], free and without a cancelled talk. */
fun assignableSlots(slots: List<TalkSlot>, today: LocalDate): List<TalkSlot> =
    slots.filter { it.date >= today && !it.talkCancelled && !it.hasAssignment }.sortedBy { it.date }

private const val REQUEST_ID_LENGTH = 20
private const val ID_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

/** A new document ID for `talkRequests` as Firestore generates it itself (20 characters). */
fun newRequestId(): String = buildString {
    repeat(REQUEST_ID_LENGTH) { append(ID_ALPHABET[Random.nextInt(ID_ALPHABET.length)]) }
}
