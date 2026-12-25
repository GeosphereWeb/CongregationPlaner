package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText

/** Talk and speaker of a slot in one line, e.g. "Nr. 12 – Thema · Muster, Max". */
internal fun slotAssignmentText(slot: TalkSlot): String =
    listOfNotNull(slotTalkText(slot), slotSpeakerText(slot)).joinToString(" · ")

/** Hint above the list while the target day for rescheduling is being picked. */
internal fun reassignBannerText(source: TalkSlot): String =
    "„${slotAssignmentText(source)}“ vom ${source.date.toDisplayText()} umplanen: Zieltag in der Liste antippen."

/** Confirmation when the target day is already occupied. */
internal fun swapQuestion(source: TalkSlot, target: TalkSlot): String =
    "Am ${target.date.toDisplayText()} ist schon „${slotAssignmentText(target)}“ eingeplant. " +
        "Sollen die Termine ${source.date.toDisplayText()} und ${target.date.toDisplayText()} tauschen?"

/** Message after rescheduling. */
internal fun reassignedMessage(from: TalkSlot, to: TalkSlot): String =
    "Umgeplant: ${from.date.toDisplayText()} → ${to.date.toDisplayText()}."
