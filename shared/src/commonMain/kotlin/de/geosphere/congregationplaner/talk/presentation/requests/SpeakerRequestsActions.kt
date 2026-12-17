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

/** Callbacks der Übersicht; gebündelt, damit die Composables überschaubare Signaturen behalten. */
internal data class SpeakerRequestsActions(
    val onNew: () -> Unit = {},
    val onContact: (OpenRequest) -> Unit = {},
    val onContactLaunched: (OpenRequest, ContactKind) -> Unit = { _, _ -> },
    /** Öffnet den externen Redner (ID) in der Rednerliste zum Bearbeiten. */
    val onOpenSpeaker: (String) -> Unit = {},
    /** Springt in die Planung am Wochenende zum Termin an diesem Tag. */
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
    val onDismissDialog: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
