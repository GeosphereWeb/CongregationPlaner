package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.list.CardHighlight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.StringResource

/** Text and colour of the status badge of a slot. */
internal data class SlotChip(val text: StringResource, val tone: StatusTone)

/**
 * Badge of a slot in the list: a scheduled slot is the normal case and an unscheduled one already shows the red
 * highlight ([slotHighlight]); both get no badge. The next slot additionally carries "Informiert" once the speaker is
 * informed.
 */
internal fun listSlotChips(slot: TalkSlot, status: SlotStatus): List<SlotChip> = when (status) {
    SlotStatus.PLANNED, SlotStatus.NOT_PLANNED -> emptyList()
    SlotStatus.NEXT -> listOfNotNull(
        slotChip(status),
        slotChip(SlotStatus.REQUESTED).takeIf { slot.isRequested },
        slotChip(SlotStatus.INFORMED).takeIf { slot.confirmed },
    )
    else -> listOf(slotChip(status))
}

/**
 * Highlight of a slot in the list: the slot of the current week (info) takes precedence over a not yet scheduled slot
 * from today on (warning); past slots are not highlighted.
 */
internal fun slotHighlight(slot: TalkSlot, today: LocalDate): CardHighlight = when {
    isCurrentWeek(slot.date, today) -> CardHighlight.Info
    slot.date >= today && planningStatus(slot) == SlotStatus.NOT_PLANNED -> CardHighlight.Warning
    else -> CardHighlight.None
}

/** True if [date] is in the same week (Monday to Sunday) as [today]. */
internal fun isCurrentWeek(date: LocalDate, today: LocalDate): Boolean = weekStartDays(date) == weekStartDays(today)

private fun weekStartDays(date: LocalDate): Long = date.toEpochDays() - (date.dayOfWeek.isoDayNumber - 1)

/** Text and colour of the status badge; the name of the week event is never in the badge but in [slotEventLine]. */
internal fun slotChip(status: SlotStatus): SlotChip = when (status) {
    SlotStatus.NEXT -> SlotChip(statusLabel(status), StatusTone.Gold)
    SlotStatus.CANCELLED -> SlotChip(statusLabel(status), StatusTone.Sky)
    SlotStatus.NOT_PLANNED -> SlotChip(statusLabel(status), StatusTone.Coral)
    SlotStatus.REQUESTED -> SlotChip(statusLabel(status), StatusTone.Gold)
    SlotStatus.PLANNED -> SlotChip(statusLabel(status), StatusTone.Sky)
    SlotStatus.INFORMED -> SlotChip(statusLabel(status), StatusTone.Mint)
}
