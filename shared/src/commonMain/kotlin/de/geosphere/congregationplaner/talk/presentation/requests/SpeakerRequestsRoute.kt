package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.talk.di.SpeakerRequestsGraph
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import kotlinx.datetime.LocalDate

@Composable
internal fun SpeakerRequestsRoute(
    currentUser: AppUser,
    onOpenSpeaker: (String) -> Unit,
    initialTarget: RequestTarget? = null,
    onTargetConsumed: () -> Unit = {},
    onOpenScheduleDate: (LocalDate) -> Unit = {},
    focusRequestId: String? = null,
) {
    val viewModel = rememberScopedViewModel { createGraph<SpeakerRequestsGraph>().speakerRequestsViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    LaunchedEffect(viewModel, initialTarget) {
        initialTarget?.let {
            viewModel.openDraftFor(it)
            onTargetConsumed()
        }
    }
    // A jump from a requested slot highlights its request.
    LaunchedEffect(viewModel, focusRequestId) { focusRequestId?.let(viewModel::focusRequest) }
    val state by viewModel.uiState.collectAsState()
    SpeakerRequestsContent(
        state = state,
        actions = SpeakerRequestsActions(
            onNew = viewModel.draft::newRequest,
            onContact = viewModel.contact::openContact,
            onContactLaunched = viewModel.contact::contactLaunched,
            onOpenSpeaker = onOpenSpeaker,
            onOpenSlot = onOpenScheduleDate,
            onContactFormChange = viewModel.contact::updateContactForm,
            onSaveContact = viewModel.contact::saveContact,
            onFilter = viewModel::selectFilter,
            onUndo = viewModel.steps::undo,
            onDeleteAttempt = viewModel.contact::deleteAttempt,
            onDismissUndo = viewModel.steps::dismissUndo,
            onRevertStep = viewModel.steps::askRevert,
            onConfirmRevert = viewModel.steps::confirmRevert,
            onAccept = viewModel.changes::accept,
            onAskDecline = viewModel.changes::askDecline,
            onConfirmDecline = viewModel.changes::confirmDecline,
            onAssign = viewModel.changes::openAssign,
            onPickDay = viewModel.changes::assign,
            onSelectSpeaker = viewModel.draft::selectSpeaker,
            onSelectExternal = viewModel.draft::selectExternalSpeaker,
            onFreeSpeaker = viewModel.draft::selectFreeSpeaker,
            onSelectTalk = viewModel.draft::selectTalk,
            onFreeTalk = viewModel.draft::selectFreeTalk,
            onNoteChange = viewModel.draft::updateNote,
            onSaveNew = viewModel.draft::saveNew,
            onAskDefer = viewModel.deferral::askDefer,
            onDeferNoteChange = viewModel.deferral::updateNote,
            onDeferReminderChange = viewModel.deferral::updateReminder,
            onConfirmDefer = viewModel.deferral::confirmDefer,
            onResume = viewModel.deferral::resume,
            onDismissDialog = viewModel::dismissDialog,
            onDismissError = viewModel::dismissError,
        ),
    )
}
