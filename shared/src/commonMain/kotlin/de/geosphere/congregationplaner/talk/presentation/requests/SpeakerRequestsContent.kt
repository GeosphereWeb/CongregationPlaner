package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_create
import congregationplaner.shared.generated.resources.request_error_save
import congregationplaner.shared.generated.resources.request_none_in_filter
import congregationplaner.shared.generated.resources.request_none_open
import congregationplaner.shared.generated.resources.request_undo
import congregationplaner.shared.generated.resources.request_view_open
import congregationplaner.shared.generated.resources.request_without_day
import de.geosphere.congregationplaner.HostPlatform
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.contactMenuEntries
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SpeedDialFab
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.button.SpeedDialItem
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SpeakerRequestsContent(
    state: SpeakerRequestsUiState,
    actions: SpeakerRequestsActions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val undo = state.undo
    val undoMessage = undo?.let { undoText(it).resolve() }.orEmpty()
    val undoLabel = stringResource(Res.string.request_undo)
    LaunchedEffect(undo) {
        if (undo != null) {
            val result = snackbar.showSnackbar(
                undoMessage,
                actionLabel = undoLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) actions.onUndo() else actions.onDismissUndo()
        }
    }
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (state.items.isNotEmpty()) {
                ViewSwitch(state, actions.onFilter)
                if (!state.showsDeferred) FilterRow(state, actions.onFilter)
            }
            RequestList(state, actions)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        if (state.canEdit && undo == null) {
            SpeedDialFab(
                items = listOf(SpeedDialItem(stringResource(Res.string.request_without_day), actions.onNew)),
                contentDescription = stringResource(Res.string.request_create),
                enabled = !state.isSaving,
                modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding * 2),
            )
        }
    }
    RequestDialogs(state, actions)
}

@Composable
private fun ViewSwitch(state: SpeakerRequestsUiState, onSelect: (RequestFilter) -> Unit) {
    val open = "${stringResource(Res.string.request_view_open)} ${state.counts[RequestFilter.ALL] ?: 0}"
    val mark = if (state.hasDueDeferred) " ⏰" else ""
    val deferred = stringResource(RequestFilter.DEFERRED.textRes)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp)) {
        SegmentedButton(
            selected = !state.showsDeferred,
            onClick = { onSelect(RequestFilter.ALL) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            label = { Text(open) },
        )
        SegmentedButton(
            selected = state.showsDeferred,
            onClick = { onSelect(RequestFilter.DEFERRED) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            label = { Text("$deferred ${state.counts[RequestFilter.DEFERRED] ?: 0}$mark") },
        )
    }
}

@Composable
private fun FilterRow(state: SpeakerRequestsUiState, onSelect: (RequestFilter) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(
            rememberScrollState(),
        ).padding(start = 16.dp, top = 12.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.filters.forEach { filter ->
            AppFilterChip(
                selected = filter == state.filter,
                onClick = { onSelect(filter) },
                label = { Text("${stringResource(filter.textRes)} ${state.counts[filter] ?: 0}") },
            )
        }
    }
}

@Composable
private fun RequestList(state: SpeakerRequestsUiState, actions: SpeakerRequestsActions) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.focusedIndex) { state.focusedIndex?.let { listState.animateScrollToItem(it) } }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        state = listState,
        // Space below the last request so that the FAB does not cover it.
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.errorMessage?.takeIf { state.showsErrorBanner }?.let { message ->
            item {
                ErrorBanner(message.resolve(), actions.onDismissError)
            }
        }
        if (state.showsEmptyState) {
            val emptyText =
                if (state.showsNoOpenRequests) Res.string.request_none_open else Res.string.request_none_in_filter
            item {
                EmptyState(
                    stringResource(emptyText),
                    actionLabel = stringResource(Res.string.request_create).takeIf { state.canEdit },
                    onAction = actions.onNew,
                )
            }
        }
        items(state.visibleItems, key = { it.request.id }) { open ->
            val contact = requestContact(open, state.speakers, state.externalSpeakers).takeIf { state.canEdit }
            val entries = contactMenuEntries(contact, includeCalls = !HostPlatform.isDesktop)
            val directorySpeakerId = requestDirectorySpeakerId(open).takeIf { state.canEdit }
            val focused = open.request.id == state.focusedRequestId
            RequestCard(open, entries, directorySpeakerId, state.canEdit, state.isSaving, actions, focused)
        }
    }
}

private val previewToday = LocalDate(2026, 11, 24)

private val previewItems = listOf(
    OpenRequest(
        SpeakerRequest(
            "r1",
            LocalDate(2026, 11, 10),
            contactAttempts = listOf(
                ContactAttempt(LocalDate(2026, 11, 12), ContactKind.CALL, ContactResult.NOT_REACHED),
            ),
        ),
        TalkSlot(
            LocalDate(2026, 12, 6),
            LocalTime(10, 0),
            talkNumber = 12,
            talkTitle = "Der Weg zum Glück",
            speakerMemberId = "m1",
            speakerLastName = "Muster",
            speakerFirstName = "Max",
            requestId = "r1",
        ),
        needsFollowUp = true,
        datePassed = false,
    ),
    OpenRequest(
        // External speaker: next to the contact attempt is the button for editing in the speaker list.
        SpeakerRequest("u1", LocalDate(2026, 11, 20), externalSpeakerId = "e1", speakerLastName = "Huber (Nord)"),
        slot = null,
        needsFollowUp = false,
        datePassed = false,
    ),
    OpenRequest(
        // Reached, no day yet: assigning is the filled button; the reminder is due.
        SpeakerRequest(
            "u2",
            LocalDate(2026, 11, 15),
            contactAttempts = listOf(
                ContactAttempt(LocalDate(2026, 11, 18), ContactKind.WHATSAPP, ContactResult.REACHED),
            ),
            speakerLastName = "Burger",
            speakerCongregation = "Bad Wiessee",
            remindOn = LocalDate(2026, 11, 23),
        ),
        slot = null,
        needsFollowUp = false,
        datePassed = false,
        reminderDue = true,
    ),
)

@ThemePreviews
@Composable
private fun SpeakerRequestsFilteredPreview() = PreviewThemeWrapper {
    SpeakerRequestsContent(
        SpeakerRequestsUiState(
            previewToday,
            previewItems,
            canEdit = true,
            isLoading = false,
            filter = RequestFilter.CONTACT,
        ),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun SpeakerRequestsPlannerPreview() = PreviewThemeWrapper {
    SpeakerRequestsContent(
        SpeakerRequestsUiState(
            previewToday,
            previewItems,
            canEdit = true,
            isLoading = false,
            // With a number the name can be tapped and opens the contact menu.
            speakers = listOf(MemberRef("m1", "Muster", "Max", mobilePhone = "0170 1234567")),
        ),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun SpeakerRequestsHelperPreview() = PreviewThemeWrapper {
    SpeakerRequestsContent(
        SpeakerRequestsUiState(previewToday, previewItems, isLoading = false),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun SpeakerRequestsEmptyPreview() = PreviewThemeWrapper {
    SpeakerRequestsContent(
        SpeakerRequestsUiState(
            previewToday,
            canEdit = true,
            isLoading = false,
            errorMessage = UiText(Res.string.request_error_save),
        ),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun SpeakerRequestsDueDeferredPreview() = PreviewThemeWrapper {
    val request = SpeakerRequest(
        "d1",
        previewToday,
        speakerLastName = "Huber",
        deferredOn = previewToday,
        remindOn = previewToday,
    )
    val due = OpenRequest(request, slot = null, needsFollowUp = false, datePassed = false, reminderDue = true)
    SpeakerRequestsContent(
        SpeakerRequestsUiState(previewToday, previewItems + due, canEdit = true, isLoading = false),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun SpeakerRequestsDeferredViewPreview() = PreviewThemeWrapper {
    val request = SpeakerRequest("d1", previewToday, speakerLastName = "Huber", deferredOn = previewToday)
    val deferred = OpenRequest(request, slot = null, needsFollowUp = false, datePassed = false)
    SpeakerRequestsContent(
        SpeakerRequestsUiState(
            previewToday,
            previewItems + deferred,
            canEdit = true,
            isLoading = false,
            filter = RequestFilter.DEFERRED,
        ),
        SpeakerRequestsActions(),
    )
}
