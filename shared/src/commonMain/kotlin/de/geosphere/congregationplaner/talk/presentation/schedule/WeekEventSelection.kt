package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

/** The current selection in the week event menu; a removed event keeps its stored name. */
internal fun weekEventSelection(slot: TalkSlot, noEvent: String): String =
    if (slot.weekEventId == null) noEvent else slot.weekEventName.orEmpty()
