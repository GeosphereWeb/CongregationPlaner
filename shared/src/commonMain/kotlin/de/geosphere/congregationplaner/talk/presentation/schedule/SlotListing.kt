package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalTime

/** The slots per month, in the order of the list. */
internal fun slotsByMonth(slots: List<TalkSlot>): List<List<TalkSlot>> = slots.groupBy { it.date.month }.values.toList()

/** Cuts the note to the allowed length; an empty note is dropped. */
internal fun TalkSlot.withLimitedNote(): TalkSlot = copy(note = note?.take(TalkSlot.MAX_NOTE_LENGTH)?.ifEmpty { null })

/** The most frequent time of the [slots]; on a tie the earliest, `null` without slots. */
internal fun commonSlotTime(slots: List<TalkSlot>): LocalTime? = slots.groupingBy { it.time }.eachCount().entries
    .sortedWith(compareBy({ -it.value }, { it.key }))
    .firstOrNull()?.key
