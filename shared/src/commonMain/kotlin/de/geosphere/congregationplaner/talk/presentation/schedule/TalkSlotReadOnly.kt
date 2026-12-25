package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

/** The information of a slot for the helper who may only read it; empty information is dropped. */
internal fun slotReadOnlyLines(slot: TalkSlot): List<String> = listOfNotNull(
    slot.weekEventName?.let { "Ereignis: $it" },
    "Zeit: ${slot.time}",
    if (slot.talkCancelled) {
        "Der Vortrag entfällt."
    } else {
        slotTalkText(slot)?.let { "Vortrag: $it" } ?: "Noch kein Vortrag gewählt"
    },
    "Redner: ${slotSpeakerLine(slot)}".takeUnless { slot.talkCancelled },
    slot.chairman?.let { "Vorsitz: ${it.displayName}" },
    slot.note?.takeIf(String::isNotBlank)?.let { "Notiz: $it" },
)
