package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.presentation.navigation.germanMonthName
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate

/** Name of the week event as a line above the title in the list; only there is it shown. */
internal fun slotEventLine(slot: TalkSlot): String? = slot.weekEventName

/** Icon name of the event type of the slot; `null` if it is missing or deleted (the list shows the square). */
internal fun slotEventIcon(slot: TalkSlot, eventTypes: List<EventType>): String? =
    slot.weekEventId?.let { id -> eventTypes.firstOrNull { it.id == id }?.icon }

/** "Nr. 12 – Thema"; without a stored topic only the number, a freely entered talk only with title. */
internal fun slotTitle(slot: TalkSlot): String = slotTalkText(slot) ?: "Noch nicht geplant"

/**
 * Title in the list with bold talk number ("**Nr. 34** – Thema"); nothing is planned on a cancelled slot, so nothing
 * is shown there.
 */
internal fun slotListTitle(slot: TalkSlot): AnnotatedString? {
    if (slot.talkCancelled) return null
    val boldLength = slot.talkNumber?.let { "Nr. $it".length } ?: 0
    val bold = AnnotatedString.Range(SpanStyle(fontWeight = FontWeight.Bold), 0, boldLength)
    return AnnotatedString(slotTitle(slot), listOf(bold))
}

/** Speaker in the list; nothing is shown on a cancelled slot (see [slotListTitle]). */
/** "Informed" can only be set for a slot with a talk and an accepted speaker that is not cancelled. */
internal val TalkSlot.canBeInformed: Boolean
    get() = hasTalk && hasSpeaker && !talkCancelled && !isRequested

internal fun slotListSpeakerLine(slot: TalkSlot): String? = slotSpeakerLine(slot).takeUnless { slot.talkCancelled }

/**
 * How the assigned speaker can be reached; `null` without a speaker, without their numbers in [speakers] or
 * [externalSpeakers] (missing permission) or without a diallable number and without e-mail.
 */
internal fun slotContact(
    slot: TalkSlot,
    speakers: List<Speaker>,
    externalSpeakers: List<ExternalSpeaker>,
): SpeakerContact? {
    val contact = when {
        slot.externalSpeakerId != null ->
            externalSpeakers.firstOrNull { it.id == slot.externalSpeakerId }
                ?.let { SpeakerContact(it.mobilePhone, it.landlinePhone, it.email) }
        slot.speakerMemberId != null ->
            speakers.firstOrNull { it.memberId == slot.speakerMemberId }
                ?.let { SpeakerContact(it.mobilePhone, it.landlinePhone) }
        else -> null
    }
    return contact?.takeIf { it.hasAnyChannel }
}

/**
 * Speaker with origin: "Muster, Max · eigene Versammlung", "Extern, Eva · Nord", a freely entered speaker only with the
 * name, or "Redner noch offen".
 */
internal fun slotSpeakerLine(slot: TalkSlot): String {
    val external = slot.externalSpeaker
    val member = slot.speaker
    return when {
        external != null -> "${personName(slot)} · ${external.congregationName}"
        member != null -> "${member.displayName} · eigene Versammlung"
        else -> slot.freeSpeakerName ?: "Redner noch offen"
    }
}

private fun personName(slot: TalkSlot): String =
    listOf(slot.speakerLastName, slot.speakerFirstName).filter { !it.isNullOrBlank() }.joinToString(", ")

/** Heading of a month group of the list, e.g. "November 2026". */
internal fun slotMonthLabel(date: LocalDate): String = "${germanMonthName(date)} ${date.year}"

/** Date for the heading of the detail area, e.g. "1. November 2026". */
internal fun slotDateHeadline(date: LocalDate): String = "${date.day}. ${germanMonthName(date)} ${date.year}"
