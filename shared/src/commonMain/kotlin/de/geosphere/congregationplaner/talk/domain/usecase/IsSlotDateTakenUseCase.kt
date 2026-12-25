package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate

/**
 * Is there already another slot on the day of [slot] than the one being moved there from [originalDate]?
 *
 * shortcut: only checked against [slots] (the loaded year); when moving across the turn of the year a slot in the other
 * year can be overwritten. If needed, read the target document before saving.
 */
@Inject
class IsSlotDateTakenUseCase {
    operator fun invoke(slots: List<TalkSlot>, slot: TalkSlot, originalDate: LocalDate?): Boolean =
        slots.any { it.date == slot.date && it.date != originalDate }
}
