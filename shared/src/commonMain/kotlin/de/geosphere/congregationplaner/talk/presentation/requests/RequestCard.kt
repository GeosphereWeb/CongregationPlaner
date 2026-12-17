package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.presentation.common.ContactMenuEntry
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactButton
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.icon.checkIcon
import de.geosphere.congregationplaner.ui.icon.deleteOutlineIcon
import de.geosphere.congregationplaner.ui.icon.todayIcon
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.user.presentation.contact.speakerProfileIcon
import de.geosphere.congregationplaner.user.presentation.contact.summarizeIcon
import kotlinx.datetime.LocalDate

/** One open request: header icons, steps and the actions that move it forward. */
@Composable
internal fun RequestCard(
    open: OpenRequest,
    contactEntries: List<ContactMenuEntry>,
    directorySpeakerId: String?,
    canEdit: Boolean,
    isSaving: Boolean,
    actions: SpeakerRequestsActions,
) {
    // Header icons as in the design: speaker details, message menu and delete side by side.
    SelectableListCard(
        selected = false,
        onSelect = {},
        onDelete = {},
        actionsEnabled = !isSaving,
        canDelete = false,
        highlight = requestHighlight(open),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(open.speakerDisplayName ?: "Ohne Redner", fontWeight = FontWeight.SemiBold)
                    Text(
                        requestSubtitle(open),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NightColors.OnBackgroundMuted,
                    )
                    open.talkLabel?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                if (canEdit) RequestHeaderIcons(open, contactEntries, directorySpeakerId, isSaving, actions)
            }
            RequestSteps(open, actions.onOpenSlot)
            if (canEdit) RequestCardActions(open, isSaving, actions)
        }
    }
}

@Composable
private fun RequestHeaderIcons(
    open: OpenRequest,
    contactEntries: List<ContactMenuEntry>,
    directorySpeakerId: String?,
    isSaving: Boolean,
    actions: SpeakerRequestsActions,
) {
    Row {
        directorySpeakerId?.let { id ->
            IconButton(onClick = { actions.onOpenSpeaker(id) }, enabled = !isSaving, modifier = Modifier.size(44.dp)) {
                Icon(speakerProfileIcon, contentDescription = "Redner bearbeiten", tint = NightColors.Lavender)
            }
        }
        if (contactEntries.isNotEmpty()) {
            SpeakerContactButton(contactEntries, plain = true) { actions.onContactLaunched(open, it) }
        }
        IconButton(onClick = { actions.onAskDecline(open) }, enabled = !isSaving, modifier = Modifier.size(44.dp)) {
            Icon(deleteOutlineIcon, contentDescription = "Anfrage löschen", tint = NightColors.Coral)
        }
    }
}

@Composable
private fun RequestCardActions(open: OpenRequest, isSaving: Boolean, actions: SpeakerRequestsActions) {
    val primary = primaryAction(open)
    // Every action carries a label; on a narrow card the row wraps.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CardAction("Kontakt", summarizeIcon, !isSaving, primary == RequestAction.CONTACT) { actions.onContact(open) }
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

private val previewCardRequest = OpenRequest(
    SpeakerRequest(
        "r1",
        LocalDate(2026, 11, 28),
        contactAttempts = listOf(ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.REACHED)),
        speakerMemberId = "m1",
        speakerLastName = "Jahr",
        speakerFirstName = "Martin",
        speakerCongregation = "Miesbach West",
    ),
    slot = null,
    needsFollowUp = false,
    datePassed = false,
)

@ThemePreviews
@Composable
private fun RequestCardPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RequestCard(
            previewCardRequest,
            listOf(ContactMenuEntry("E-Mail", "mailto:martin@example.org", ContactKind.EMAIL)),
            directorySpeakerId = "m1",
            canEdit = true,
            isSaving = false,
            actions = SpeakerRequestsActions(),
        )
        // Helper view: no header icons and no actions.
        RequestCard(previewCardRequest, emptyList(), null, canEdit = false, isSaving = false, SpeakerRequestsActions())
    }
}
