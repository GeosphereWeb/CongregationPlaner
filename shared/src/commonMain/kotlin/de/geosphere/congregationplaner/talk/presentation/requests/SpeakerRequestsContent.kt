package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.ContactMenuEntry
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactButton
import de.geosphere.congregationplaner.talk.presentation.common.contactMenuEntries
import de.geosphere.congregationplaner.talk.presentation.schedule.SlotStatus
import de.geosphere.congregationplaner.talk.presentation.schedule.slotChip
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SpeedDialFab
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.button.SpeedDialItem
import de.geosphere.congregationplaner.ui.chip.VerticalStatusTag
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.icon.editIcon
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
    Box(modifier.fillMaxSize()) {
        RequestList(state, actions)
        if (state.canEdit) {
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
private fun RequestList(state: SpeakerRequestsUiState, actions: SpeakerRequestsActions) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
        items(state.items, key = { it.request.id }) { open ->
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
        // Wie in der Wochenplanung: rechts die senkrechte Marke „Angefragt“ über die ganze Kartenhöhe.
        Row(Modifier.height(IntrinsicSize.Min)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RequestCardBody(open, canEdit, isSaving, directorySpeakerId, actions)
            }
            val tag = slotChip(SlotStatus.REQUESTED)
            VerticalStatusTag(tag.text, tag.tone, Modifier.fillMaxHeight().padding(start = 4.dp))
        }
    }
}

@Composable
private fun RequestCardBody(
    open: OpenRequest,
    canEdit: Boolean,
    isSaving: Boolean,
    directorySpeakerId: String?,
    actions: SpeakerRequestsActions,
) {
    Text(open.speakerDisplayName ?: "Ohne Redner", fontWeight = FontWeight.SemiBold)
    Text(requestDayText(open), style = MaterialTheme.typography.bodyMedium)
    open.talkLabel?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    Text(requestStatusText(open.request), style = MaterialTheme.typography.bodySmall)
    // Every action carries a label; on a narrow card the row wraps.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        open.slot?.let { slot ->
            TextButton(onClick = { actions.onOpenSlot(slot.date) }, enabled = !isSaving) { Text("Zum Termin") }
        }
        if (canEdit) {
            CardAction("Kontakt", summarizeIcon, !isSaving) { actions.onContact(open) }
            directorySpeakerId?.let { id -> CardAction("Redner", editIcon, !isSaving) { actions.onOpenSpeaker(id) } }
            if (open.slot != null) {
                TextButton(onClick = { actions.onAccept(open) }, enabled = !isSaving) { Text("Zugesagt") }
            } else {
                TextButton(onClick = { actions.onAssign(open) }, enabled = !isSaving) { Text("Tag zuweisen") }
            }
        }
    }
}

@Composable
private fun CardAction(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label)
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
)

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
