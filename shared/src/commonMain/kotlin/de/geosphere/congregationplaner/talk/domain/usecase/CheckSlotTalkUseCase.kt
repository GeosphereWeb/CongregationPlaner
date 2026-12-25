package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.asOf
import dev.zacsweers.metro.Inject

/**
 * How the talk of a slot fits the talk list.
 *
 * @param outdatedTitle The title valid on the day of the slot if it differs from the stored one; otherwise `null`.
 * @param inactiveNumber The number if the talk is not valid in the country list on the day of the slot; otherwise
 *   `null`.
 * @param disabledNumber The number if the talk is valid but the congregation has paused it on that day; otherwise
 *   `null`.
 * @param talksOnDate The talk list with the titles valid on the day of the slot (for the selection).
 */
data class SlotTalkCheck(
    val outdatedTitle: String? = null,
    val inactiveNumber: Int? = null,
    val disabledNumber: Int? = null,
    val talksOnDate: List<Talk> = emptyList(),
)

/**
 * Checks the talk of a slot against the talk list (ADR-0046). Freely entered talks and numbers no longer in the list
 * never count as outdated.
 */
@Inject
class CheckSlotTalkUseCase {
    operator fun invoke(slot: TalkSlot, talks: List<Talk>): SlotTalkCheck {
        val talk = talks.firstOrNull { it.number == slot.talkNumber }
        // The country wins: a congregation can not switch a talk back on that the country made inactive.
        val inactive = talk != null && !talk.isListedOn(slot.date)
        return SlotTalkCheck(
            outdatedTitle = talk?.titleOn(slot.date)?.takeIf { it != slot.talkTitle },
            inactiveNumber = talk?.number?.takeIf { inactive },
            disabledNumber = talk?.takeIf { !inactive && !it.isAvailableOn(slot.date) }?.number,
            talksOnDate = talks.asOf(slot.date),
        )
    }
}
