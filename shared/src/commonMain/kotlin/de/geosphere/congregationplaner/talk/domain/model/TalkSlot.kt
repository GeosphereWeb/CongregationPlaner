package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * A meeting day in the talk planning from `…/congregation/{id}/talkSchedule/{yyyy-MM-dd}`.
 * The date is also the document ID.
 *
 * @param weekEventId The week event from the list of the country; the name is stored too so that old slots stay
 *   readable when the list changes.
 * @param talkCancelled `true` if no talk is given on this day; the default is [WeekEvent.cancelsTalk], the planner can
 *   override it.
 * @param talkNumber Number of the talk from the talk list; the title is stored too so that old slots stay unchanged
 *   when the title in the list changes. A title without number is a freely entered talk that is not in the list.
 * @param speakerMemberId The member of the congregation who gives the talk; last and first name are stored as a
 *   snapshot. The three speaker fields belong together.
 * @param externalSpeakerId Instead of a member an external speaker from the list of the congregation; last name, first
 *   name and [speakerCongregation] (their congregation) are a snapshot. A slot has at most one of [speakerMemberId]
 *   and [externalSpeakerId]. A name without both IDs is a freely entered speaker who is in no list; the name is then
 *   complete in [speakerLastName].
 * @param confirmed `true` if the planner has confirmed the slot (e.g. because the speaker accepted); older slots
 *   without the field count as unconfirmed.
 * @param note Free note of the planner on the slot (at most [MAX_NOTE_LENGTH] characters); `null` = none.
 * @param requestId The open request to this speaker in `talkRequests` (ADR-0039); `null` = no request open (the speaker
 *   accepted or none is entered).
 * @param chairmanMemberId The member who presides over the meeting (chairman); last and first name are stored as a
 *   snapshot like the speaker's, the three fields belong together.
 */
data class TalkSlot(
    val date: LocalDate,
    val time: LocalTime,
    val weekEventId: String? = null,
    val weekEventName: String? = null,
    val talkCancelled: Boolean = false,
    val talkNumber: Int? = null,
    val talkTitle: String? = null,
    val speakerMemberId: String? = null,
    val speakerLastName: String? = null,
    val speakerFirstName: String? = null,
    val chairmanMemberId: String? = null,
    val chairmanLastName: String? = null,
    val chairmanFirstName: String? = null,
    val externalSpeakerId: String? = null,
    val speakerCongregation: String? = null,
    val confirmed: Boolean = false,
    val note: String? = null,
    val requestId: String? = null,
) {
    /** Document ID in Firestore: ISO date `yyyy-MM-dd`. */
    val id: String get() = date.toString()

    val speaker: Speaker?
        get() = speakerMemberId?.let { Speaker(it, speakerLastName.orEmpty(), speakerFirstName.orEmpty()) }

    val externalSpeaker: ExternalSpeaker?
        get() = externalSpeakerId?.let {
            ExternalSpeaker(it, speakerLastName.orEmpty(), speakerFirstName.orEmpty(), speakerCongregation.orEmpty())
        }

    val chairman: Chairman?
        get() = chairmanMemberId?.let { Chairman(it, chairmanLastName.orEmpty(), chairmanFirstName.orEmpty()) }

    /** `true` if a member, an external or a freely entered speaker is assigned. */
    val hasSpeaker: Boolean get() = speakerMemberId != null || externalSpeakerId != null || speakerLastName != null

    /** The freely entered speaker (without member and without external speaker); `null` if there is none. */
    val freeSpeakerName: String?
        get() = speakerLastName.takeIf { speakerMemberId == null && externalSpeakerId == null }

    /** Display name of the speaker, whether member, external or freely entered speaker. */
    val speakerDisplayName: String?
        get() = externalSpeaker?.displayName ?: speaker?.displayName ?: freeSpeakerName

    /** `true` while the request to the speaker is open. */
    val isRequested: Boolean get() = requestId != null

    /** `true` if a talk from the list or a freely entered talk is selected. */
    val hasTalk: Boolean get() = talkNumber != null || talkTitle != null

    /** `true` for a freely entered talk: title without number. */
    val isFreeTalk: Boolean get() = talkNumber == null && talkTitle != null

    /** The title entered by hand, so that it can be edited; empty for a talk from the list. */
    val freeTalkTitle: String get() = talkTitle.takeIf { isFreeTalk }.orEmpty()

    companion object {
        const val MAX_WEEK_EVENT_NAME_LENGTH = 100
        const val MAX_TALK_TITLE_LENGTH = 200
        const val MAX_PERSON_NAME_LENGTH = 100
        const val MAX_NOTE_LENGTH = 500
    }
}

/** `true` if [other] has the same speaker (member, external or freely entered speaker). */
fun TalkSlot.sameSpeakerAs(other: TalkSlot): Boolean = speakerMemberId == other.speakerMemberId &&
    externalSpeakerId == other.externalSpeakerId &&
    freeSpeakerName == other.freeSpeakerName

/**
 * The talk as text: "Nr. 12 – title", without title only the number, freely entered only the title; otherwise `null`.
 */
fun TalkSlot.talkLabel(): String? {
    val title = talkTitle?.takeIf { it.isNotBlank() }
    val number = talkNumber ?: return title
    return title?.let { "Nr. $number – $it" } ?: "Nr. $number"
}

/**
 * A talk from the talk list of the country (`…/country/{id}/talkCatalog/{Nummer}`). The number stays stable; the talk
 * consists of 1 to [MAX_VERSIONS] title versions with validity period (ADR-0046). On a day without a valid version it
 * is not available.
 */
/**
 * [pause] is the pause of the country, [congregationPause] that of the own congregation; the country overrides the
 * congregation, which can only disable additionally.
 */
data class Talk(
    val number: Int,
    val versions: List<TalkVersion>,
    val pause: TalkPause? = null,
    val congregationPause: TalkPause? = null,
) {
    /** A talk with a title without time limit. */
    constructor(number: Int, title: String) : this(number, listOf(TalkVersion(title)))

    /**
     * The version for the [date]: the one covering the day; otherwise the one that started last before it (e.g. after a
     * withdrawal), otherwise the earliest.
     */
    fun versionOn(date: LocalDate): TalkVersion {
        val sorted = versions.sortedByStart()
        return sorted.firstOrNull { it.covers(date) }
            ?: sorted.lastOrNull { it.validFrom == null || it.validFrom <= date }
            ?: sorted.first()
    }

    fun titleOn(date: LocalDate): String = versionOn(date).title

    /**
     * Whether the talk is valid in the country list on [date]: a version covers the day, the country pause does not.
     */
    fun isListedOn(date: LocalDate): Boolean = versions.any { it.covers(date) } && pause?.covers(date) != true

    /** Whether the talk is available in the own congregation on [date]: valid in the country and not paused here. */
    fun isAvailableOn(date: LocalDate): Boolean = isListedOn(date) && congregationPause?.covers(date) != true

    /** The talk with only its version on [date], e.g. for the selection on a slot. */
    fun asOf(date: LocalDate): Talk = copy(versions = listOf(versionOn(date)))

    companion object {
        const val MAX_NUMBER = 9999
        const val MAX_VERSIONS = 10
    }
}

/** A title of a talk, valid from [validFrom] to [validTo] inclusive; `null` means open. */
data class TalkVersion(val title: String, val validFrom: LocalDate? = null, val validTo: LocalDate? = null) {
    fun covers(date: LocalDate): Boolean =
        (validFrom == null || validFrom <= date) && (validTo == null || date <= validTo)
}

/** The talks with the title that applies on [date]. */
fun List<Talk>.asOf(date: LocalDate): List<Talk> = map { it.asOf(date) }

/**
 * A member of the congregation as selected as speaker or chairman in a slot; [talkNumbers] are the talks of a speaker
 * (empty = unknown).
 */
data class MemberRef(
    val memberId: String,
    val lastName: String,
    val firstName: String,
    val mobilePhone: String = "",
    val landlinePhone: String = "",
    val talkNumbers: List<Int> = emptyList(),
) {
    val displayName: String get() = listOf(lastName, firstName).filter(String::isNotBlank).joinToString(", ")
}

/**
 * A speaker from another congregation that a planner maintains in the list of their congregation
 * (`externalSpeakers/{id}`). [id] is empty while not saved yet; [talkNumbers] are the talks they give (empty =
 * unknown). [excludedFromPlanning]: the planner no longer offers them for selection. [congregationId], [circuitId] and
 * [circuitName] place them in the directory (empty if unknown) so that the selection can filter by them.
 */
data class ExternalSpeaker(
    val id: String,
    val lastName: String,
    val firstName: String,
    val congregationName: String,
    val mobilePhone: String = "",
    val landlinePhone: String = "",
    val talkNumbers: List<Int> = emptyList(),
    val excludedFromPlanning: Boolean = false,
    val congregationId: String = "",
    val circuitId: String = "",
    val circuitName: String = "",
    val email: String = "",
    /** Rating from the speaker list, 0 = none. */
    val ranking: Int = 0,
) {
    val displayName: String
        get() = listOf(lastName, firstName).filter(String::isNotBlank).joinToString(", ") + " ($congregationName)"
}

/** Members with `isSpeaker`. */
typealias Speaker = MemberRef

/** Brothers with the appointment elder or ministerial servant. */
typealias Chairman = MemberRef

/** A week event (e.g. circuit overseer visit); the list applies to all congregations and circuits. */
data class WeekEvent(val id: String, val name: String, val cancelsTalk: Boolean = false)

sealed class TalkScheduleException(message: String) : Exception(message) {
    class NotAllowed : TalkScheduleException("Du darfst die Vortragsplanung nicht bearbeiten.")

    /** A member would be put on a day of their absence (CP-304). */
    class PersonAbsent(val name: String) : TalkScheduleException("$name ist an diesem Tag abwesend.")

    class InvalidWeekEvent :
        TalkScheduleException(
            "Das Wochenereignis ist ungültig (höchstens ${TalkSlot.MAX_WEEK_EVENT_NAME_LENGTH} Zeichen).",
        )

    class InvalidSpeaker :
        TalkScheduleException(
            "Der Redner ist ungültig: Familienname erforderlich, Namen mit höchstens " +
                "${TalkSlot.MAX_PERSON_NAME_LENGTH} Zeichen.",
        )

    class InvalidNote :
        TalkScheduleException("Die Notiz darf höchstens ${TalkSlot.MAX_NOTE_LENGTH} Zeichen haben.")

    class CongregationNotFound : TalkScheduleException("Die Versammlungsdaten wurden nicht gefunden.")

    class InvalidChairman :
        TalkScheduleException(
            "Der Vorsitzende ist ungültig: Familienname erforderlich, Namen mit höchstens " +
                "${TalkSlot.MAX_PERSON_NAME_LENGTH} Zeichen.",
        )

    class SpeakerIsChairman : TalkScheduleException("Redner und Vorsitzender dürfen nicht dieselbe Person sein.")

    class NothingToReassign : TalkScheduleException("An diesem Termin ist kein Vortrag und kein Redner eingeplant.")

    class TargetCancelled : TalkScheduleException("Am gewählten Tag entfällt der Vortrag.")

    class SameDay : TalkScheduleException("Bitte wähle einen anderen Tag.")

    class InvalidRequest :
        TalkScheduleException("Eine Anfrage braucht einen Redner und einen Tag, an dem der Vortrag stattfindet.")

    class SlotChanged :
        TalkScheduleException("Der Termin wurde inzwischen geändert; Rückgängig ist nicht mehr möglich.")

    class InvalidContactAttempt :
        TalkScheduleException(
            "Der Kontaktversuch ist ungültig: Notiz höchstens ${SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH} Zeichen, " +
                "höchstens ${SpeakerRequest.MAX_ATTEMPTS} Versuche.",
        )

    class TargetTaken : TalkScheduleException("Am gewählten Tag ist schon ein Vortrag oder Redner eingeplant.")

    class RequestNotFound : TalkScheduleException("Die Anfrage gibt es nicht mehr.")

    class InvalidTalk :
        TalkScheduleException(
            "Der Vortrag ist ungültig: Nummer ab 1 und ein Titel mit höchstens " +
                "${TalkSlot.MAX_TALK_TITLE_LENGTH} Zeichen.",
        )
}
