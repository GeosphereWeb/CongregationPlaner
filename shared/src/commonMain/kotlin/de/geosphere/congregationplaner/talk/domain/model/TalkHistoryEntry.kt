package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * When a talk was given in the congregation. The history is computed from the slots ([talkHistoryOf]); a talk without
 * entry has never been given. A day is added later as a slot in the past.
 *
 * @param heldOn The days on which the talk was given or is scheduled; ascending and never empty.
 * @param speakers The speaker per day from [heldOn] as display name of the slot; days without speaker are missing.
 */
data class TalkHistoryEntry(
    val talkNumber: Int,
    val heldOn: List<LocalDate>,
    val speakers: Map<LocalDate, String> = emptyMap(),
) {
    /** The day on which the talk was last given. */
    val lastHeldOn: LocalDate? get() = heldOn.maxOrNull()
}

/**
 * The history from the [slots]: per talk number the days with speaker, sorted by number. Only a slot with a talk that
 * is not cancelled counts; a scheduled slot in the future already counts.
 */
fun talkHistoryOf(slots: List<TalkSlot>): List<TalkHistoryEntry> = slots
    .filter { it.talkNumber != null && !it.talkCancelled }
    .groupBy { requireNotNull(it.talkNumber) }
    .map { (number, held) ->
        TalkHistoryEntry(
            talkNumber = number,
            heldOn = held.map { it.date }.distinct().sorted(),
            speakers = held.mapNotNull { slot -> slot.speakerDisplayName?.let { slot.date to it } }.toMap(),
        )
    }.sortedBy { it.talkNumber }
