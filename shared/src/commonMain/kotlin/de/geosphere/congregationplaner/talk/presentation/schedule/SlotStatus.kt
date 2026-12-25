package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.upcomingTalkSlots
import kotlinx.datetime.LocalDate

/**
 * Where a slot of the talk planning stands; determines the badge in list and detail. Talk and speaker are always
 * planned together: if one is missing, the slot is [NOT_PLANNED]. [REQUESTED] means the request to the speaker is still
 * open (ADR-0039). [INFORMED] means the speaker was reminded of the slot (field `confirmed`). [NEXT] is only a badge,
 * not a planning state of its own.
 */
enum class SlotStatus {
    NEXT,
    CANCELLED,
    NOT_PLANNED,
    REQUESTED,
    PLANNED,
    INFORMED,
}

/**
 * The states by which the list is counted and filtered, in display order. "Informed" is no filter of its own: informed
 * slots count as "planned" (see [filterStatus]).
 */
internal val FILTER_STATUSES =
    listOf(SlotStatus.NOT_PLANNED, SlotStatus.REQUESTED, SlotStatus.PLANNED, SlotStatus.CANCELLED)

/** Planning state without the badge "next". */
internal fun planningStatus(slot: TalkSlot): SlotStatus = slotStatus(slot, nextSlotDate = null)

/** The filter a slot belongs to: like [planningStatus], except that "informed" counts as "planned". */
internal fun filterStatus(slot: TalkSlot): SlotStatus =
    planningStatus(slot).let { if (it == SlotStatus.INFORMED) SlotStatus.PLANNED else it }

/** How many slots there are per state in [FILTER_STATUSES]; states without a slot are missing from the map. */
internal fun statusCounts(slots: List<TalkSlot>): Map<SlotStatus, Int> = slots.groupingBy(::filterStatus).eachCount()

/** Slots whose state is in [filter]; an empty filter shows all. Several states add up. */
internal fun filterSlots(slots: List<TalkSlot>, filter: Set<SlotStatus>): List<TalkSlot> =
    if (filter.isEmpty()) slots else slots.filter { filterStatus(it) in filter }

internal fun statusLabel(status: SlotStatus): String = when (status) {
    SlotStatus.NEXT -> "Nächster"
    SlotStatus.CANCELLED -> "Entfällt"
    SlotStatus.NOT_PLANNED -> "Nicht geplant"
    SlotStatus.REQUESTED -> "Angefragt"
    SlotStatus.PLANNED -> "Geplant"
    SlotStatus.INFORMED -> "Informiert"
}

/** The first slot from [today] on at which a talk is given; cancelled slots do not count. */
internal fun nextSlotDate(slots: List<TalkSlot>, today: LocalDate): LocalDate? =
    slots.upcomingTalkSlots(today).firstOrNull()?.date

/**
 * Order of checking: cancelled, next slot, then by completeness. "Next" thus applies only to a slot at which a talk
 * takes place.
 */
internal fun slotStatus(slot: TalkSlot, nextSlotDate: LocalDate?): SlotStatus = when {
    slot.talkCancelled -> SlotStatus.CANCELLED
    slot.date == nextSlotDate -> SlotStatus.NEXT
    slot.isRequested -> SlotStatus.REQUESTED
    !slot.hasTalk || !slot.hasSpeaker -> SlotStatus.NOT_PLANNED
    slot.confirmed -> SlotStatus.INFORMED
    else -> SlotStatus.PLANNED
}
