package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate

/** Callbacks of the overview; bundled so that the composables keep manageable signatures. */
internal data class SpeakerRequestsActions(
    val onNew: () -> Unit = {},
    val onContact: (OpenRequest) -> Unit = {},
    val onContactLaunched: (OpenRequest, ContactKind) -> Unit = { _, _ -> },
    /** Opens the external speaker (ID) in the speaker list for editing. */
    val onOpenSpeaker: (String) -> Unit = {},
    /** Jumps into the weekend planning to the slot on this day. */
    val onOpenSlot: (LocalDate) -> Unit = {},
    val onContactFormChange: (ContactForm) -> Unit = {},
    val onSaveContact: () -> Unit = {},
    /** Deletes one attempt from the history on the contact page. */
    val onDeleteAttempt: (ContactAttempt) -> Unit = {},
    val onFilter: (RequestFilter) -> Unit = {},
    val onUndo: () -> Unit = {},
    /** Asks before taking a done step back. */
    val onRevertStep: (OpenRequest, RequestStep) -> Unit = { _, _ -> },
    val onConfirmRevert: () -> Unit = {},
    val onDismissUndo: () -> Unit = {},
    val onAccept: (OpenRequest) -> Unit = {},
    val onAskDecline: (OpenRequest) -> Unit = {},
    val onConfirmDecline: () -> Unit = {},
    val onAssign: (OpenRequest) -> Unit = {},
    val onPickDay: (TalkSlot) -> Unit = {},
    val onSelectSpeaker: (MemberRef?) -> Unit = {},
    val onSelectExternal: (ExternalSpeaker?) -> Unit = {},
    val onFreeSpeaker: (String) -> Unit = {},
    val onSelectTalk: (Talk?) -> Unit = {},
    val onFreeTalk: (String) -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    val onSaveNew: () -> Unit = {},
    val onAskDefer: (OpenRequest) -> Unit = {},
    val onDeferNoteChange: (String) -> Unit = {},
    val onDeferReminderChange: (LocalDate?) -> Unit = {},
    val onConfirmDefer: () -> Unit = {},
    val onResume: (OpenRequest) -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
