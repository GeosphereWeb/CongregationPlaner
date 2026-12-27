package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_no_talk
import congregationplaner.shared.generated.resources.planning_ro_cancelled
import congregationplaner.shared.generated.resources.planning_ro_chairman
import congregationplaner.shared.generated.resources.planning_ro_event
import congregationplaner.shared.generated.resources.planning_ro_note
import congregationplaner.shared.generated.resources.planning_ro_speaker
import congregationplaner.shared.generated.resources.planning_ro_talk
import congregationplaner.shared.generated.resources.planning_ro_time
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

/** The information of a slot for the helper who may only read it; empty information is dropped. */
internal fun slotReadOnlyLines(slot: TalkSlot, ownCongregation: String, speakerOpen: String): List<UiText> =
    listOfNotNull(
        slot.weekEventName?.let { UiText(Res.string.planning_ro_event, listOf(it)) },
        UiText(Res.string.planning_ro_time, listOf(slot.time.toString())),
        if (slot.talkCancelled) {
            UiText(Res.string.planning_ro_cancelled)
        } else {
            slotTalkText(slot)?.let { UiText(Res.string.planning_ro_talk, listOf(it)) }
                ?: UiText(Res.string.planning_no_talk)
        },
        UiText(Res.string.planning_ro_speaker, listOf(slotSpeakerLine(slot, ownCongregation, speakerOpen)))
            .takeUnless { slot.talkCancelled },
        slot.chairman?.let { UiText(Res.string.planning_ro_chairman, listOf(it.displayName)) },
        slot.note?.takeIf(String::isNotBlank)?.let { UiText(Res.string.planning_ro_note, listOf(it)) },
    )
