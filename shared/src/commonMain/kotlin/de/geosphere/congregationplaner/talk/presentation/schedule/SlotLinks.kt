package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_speaker_link
import congregationplaner.shared.generated.resources.planning_talk_link

/** Hint on the talk card when it leads to the talk history. */
internal val TALK_LINK_HINT = Res.string.planning_talk_link

/** Hint on the speaker card when it leads to the speaker list. */
internal val SPEAKER_LINK_HINT = Res.string.planning_speaker_link

/**
 * The talk the editor can jump to in the talk history; `null` without talk number and while changes are unsaved or
 * being saved, because they would be lost when switching.
 */
internal fun TalkSlotEditorState.historyTalkNumber(isSaving: Boolean): Int? =
    slot.talkNumber.takeUnless { isDirty || isSaving }

/**
 * The external speaker whose entry in the speaker list the editor can open; own members and freely entered speakers are
 * not in the speaker list. `null` also while changes are unsaved.
 */
internal fun TalkSlotEditorState.directorySpeakerId(isSaving: Boolean): String? =
    slot.externalSpeakerId.takeUnless { isDirty || isSaving }

/**
 * The open request the editor can jump to; `null` without a request and while changes are unsaved or being saved.
 */
internal fun TalkSlotEditorState.openRequestId(isSaving: Boolean): String? =
    slot.requestId.takeUnless { isDirty || isSaving }

/** The addition of a field card including the hint about the jump; `null` if both are missing. */
internal fun withLinkHint(supporting: String?, linkHint: String?): String? =
    listOfNotNull(supporting, linkHint).joinToString("\n").ifEmpty { null }
