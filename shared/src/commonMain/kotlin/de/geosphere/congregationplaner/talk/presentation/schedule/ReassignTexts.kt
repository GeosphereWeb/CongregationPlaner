package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_reassign_banner
import congregationplaner.shared.generated.resources.planning_reassigned
import congregationplaner.shared.generated.resources.planning_swap_message
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

/** Talk and speaker of a slot in one line, e.g. "Nr. 12 – Thema · Muster, Max". */
internal fun slotAssignmentText(slot: TalkSlot): String =
    listOfNotNull(slotTalkText(slot), slotSpeakerText(slot)).joinToString(" · ")

/** Hint above the list while the target day for rescheduling is being picked. */
internal fun reassignBannerText(source: TalkSlot): UiText =
    UiText(Res.string.planning_reassign_banner, listOf(slotAssignmentText(source), source.date))

/** Confirmation when the target day is already occupied. */
internal fun swapQuestion(source: TalkSlot, target: TalkSlot): UiText = UiText(
    Res.string.planning_swap_message,
    listOf(target.date, slotAssignmentText(target), source.date),
)

/** Message after rescheduling. */
internal fun reassignedMessage(from: TalkSlot, to: TalkSlot): UiText =
    UiText(Res.string.planning_reassigned, listOf(from.date, to.date))
