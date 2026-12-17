package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.HostPlatform
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.ContactMenuEntry
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactButton
import de.geosphere.congregationplaner.talk.presentation.common.contactMenuEntries
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SpeedDialFab
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.button.SpeedDialItem
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.icon.checkIcon
import de.geosphere.congregationplaner.ui.icon.editIcon
import de.geosphere.congregationplaner.ui.icon.todayIcon
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.user.presentation.contact.summarizeIcon
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

@Composable
internal fun SpeakerRequestsContent(
    state: SpeakerRequestsUiState,
    actions: SpeakerRequestsActions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val undo = state.undo
    LaunchedEffect(undo) {
        if (undo != null) {
            val result = snackbar.showSnackbar(
                acceptedText(undo),
                actionLabel = "Rückgängig",
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) actions.onUndoAccept() else actions.onDismissUndo()
        }
    }
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (state.items.isNotEmpty()) FilterRow(state.filter, state.counts, actions.onFilter)
            RequestList(state, actions)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        if (state.canEdit && undo == null) {
            SpeedDialFab(
                items = listOf(SpeedDialItem("Anfrage ohne Tag", actions.onNew)),
                contentDescription = "Anfrage anlegen",
                enabled = !state.isSaving,
                modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding * 2),
            )
        }
    }
    RequestDialogs(state, actions)
}

@Composable
private fun FilterRow(selected: RequestFilter, counts: Map<RequestFilter, Int>, onSelect: (RequestFilter) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(
            rememberScrollState(),
        ).padding(start = 16.dp, top = 12.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RequestFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text("${filter.label} ${counts[filter] ?: 0}") },
            )
        }
    }
}

@Composable
private fun RequestList(state: SpeakerRequestsUiState, actions: SpeakerRequestsActions) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        // Platz unter der letzten Anfrage, damit der FAB sie nicht verdeckt.
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.errorMessage?.takeIf { state.dialog == null }?.let { message ->
            item {
                ErrorBanner(message, actions.onDismissError)
            }
        }
        if (!state.isLoading && state.items.isEmpty()) {
            item {
                EmptyState(
                    "Keine offenen Anfragen.",
                    actionLabel = "Anfrage anlegen".takeIf { state.canEdit },
                    onAction = actions.onNew,
                )
            }
        }
        items(state.visibleItems, key = { it.request.id }) { open ->
            val contact = requestContact(open, state.speakers, state.externalSpeakers).takeIf { state.canEdit }
            val entries = contactMenuEntries(contact, includeCalls = !HostPlatform.isDesktop)
            val directorySpeakerId = requestDirectorySpeakerId(open).takeIf { state.canEdit }
            RequestCard(open, entries, directorySpeakerId, state.canEdit, state.isSaving, actions)
        }
    }
}

@Composable
private fun RequestCard(
    open: OpenRequest,
    contactEntries: List<ContactMenuEntry>,
    directorySpeakerId: String?,
    canEdit: Boolean,
    isSaving: Boolean,
    actions: SpeakerRequestsActions,
) {
    SelectableListCard(
        selected = false,
        onSelect = {},
        onDelete = { actions.onAskDecline(open) },
        actionsEnabled = !isSaving,
        canDelete = canEdit,
        highlight = requestHighlight(open),
        topAction = contactEntries.takeIf { it.isNotEmpty() }?.let { entries ->
            { SpeakerContactButton(entries) { actions.onContactLaunched(open, it) } }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(open.speakerDisplayName ?: "Ohne Redner", fontWeight = FontWeight.SemiBold)
                Text(
                    requestSubtitle(open),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NightColors.OnBackgroundMuted,
                )
                open.talkLabel?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            RequestSteps(open, actions.onOpenSlot)
            if (canEdit) RequestCardActions(open, isSaving, directorySpeakerId, actions)
        }
    }
}

@Composable
private fun RequestCardActions(
    open: OpenRequest,
    isSaving: Boolean,
    directorySpeakerId: String?,
    actions: SpeakerRequestsActions,
) {
    val primary = primaryAction(open)
    // Every action carries a label; on a narrow card the row wraps.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CardAction("Kontakt", summarizeIcon, !isSaving, primary == RequestAction.CONTACT) { actions.onContact(open) }
        directorySpeakerId?.let { id ->
            CardAction("Redner", editIcon, !isSaving, isPrimary = false) { actions.onOpenSpeaker(id) }
        }
        if (open.slot != null) {
            CardAction("Zugesagt", checkIcon, !isSaving, primary == RequestAction.ACCEPT) { actions.onAccept(open) }
        } else {
            CardAction("Tag zuweisen", todayIcon, !isSaving, primary == RequestAction.ASSIGN) { actions.onAssign(open) }
        }
    }
}

@Composable
private fun CardAction(label: String, icon: ImageVector, enabled: Boolean, isPrimary: Boolean, onClick: () -> Unit) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
    if (isPrimary) {
        Button(onClick = onClick, enabled = enabled, content = content)
    } else {
        TextButton(onClick = onClick, enabled = enabled, content = content)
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
        // Externer Redner: neben dem Kontaktversuch steht der Knopf zum Bearbeiten in der Rednerliste.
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
            // Mit Nummer ist der Name antippbar und öffnet das Kontaktmenü.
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
        SpeakerRequestsUiState(previewToday, canEdit = true, isLoading = false, errorMessage = "Keine Verbindung."),
        SpeakerRequestsActions(),
    )
}
