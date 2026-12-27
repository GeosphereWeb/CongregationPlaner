package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_replace_request
import congregationplaner.shared.generated.resources.planning_the_speaker
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.sameSpeakerAs

/**
 * Placeholder in the editor for a request that does not exist yet; saving (SaveEditedSlotUseCase) assigns the real ID
 * and always replaces the value.
 */
internal const val NEW_REQUEST_ID = "new"

/** A request needs a speaker and a talk that is not cancelled. */
internal val TalkSlot.canBeRequested: Boolean get() = hasSpeaker && !talkCancelled

/** The slot with the "requested" switch on or off; a requested one is never "informed". */
internal fun TalkSlot.withRequested(requested: Boolean, original: TalkSlot?): TalkSlot = if (requested) {
    copy(requestId = original?.requestId ?: NEW_REQUEST_ID, confirmed = false)
} else {
    copy(requestId = null)
}

/** Confirmation when saving deletes an open request because the speaker was replaced or removed. */
internal fun requestReplacementWarning(original: TalkSlot?, edited: TalkSlot): UiText? =
    original?.takeIf { it.isRequested && !it.sameSpeakerAs(edited) }?.let {
        val name: Any = it.speakerDisplayName ?: UiText(Res.string.planning_the_speaker)
        UiText(Res.string.planning_replace_request, listOf(name))
    }
