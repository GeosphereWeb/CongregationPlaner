package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

internal const val NO_WEEK_EVENT = "Kein Ereignis"

/** The current selection in the week event menu; a removed event keeps its stored name. */
internal fun weekEventSelection(slot: TalkSlot): String =
    if (slot.weekEventId == null) NO_WEEK_EVENT else slot.weekEventName.orEmpty()
