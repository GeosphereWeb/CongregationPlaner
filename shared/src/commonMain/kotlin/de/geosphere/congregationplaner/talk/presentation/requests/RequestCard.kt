package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_kind_email
import congregationplaner.shared.generated.resources.request_accept
import congregationplaner.shared.generated.resources.request_add_contact
import congregationplaner.shared.generated.resources.request_assign_day
import congregationplaner.shared.generated.resources.request_defer
import congregationplaner.shared.generated.resources.request_delete
import congregationplaner.shared.generated.resources.request_edit_speaker
import congregationplaner.shared.generated.resources.request_no_speaker
import congregationplaner.shared.generated.resources.request_resume
import congregationplaner.shared.generated.resources.request_to_slot
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.ContactMenuEntry
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactButton
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.icon.checkIcon
import de.geosphere.congregationplaner.ui.icon.deleteOutlineIcon
import de.geosphere.congregationplaner.ui.icon.pauseIcon
import de.geosphere.congregationplaner.ui.icon.todayIcon
import de.geosphere.congregationplaner.user.presentation.contact.speakerProfileIcon
import de.geosphere.congregationplaner.user.presentation.contact.summarizeIcon
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** One open request: header icons, steps and the actions that move it forward. */
@Composable
internal fun RequestCard(
    open: OpenRequest,
    contactEntries: List<ContactMenuEntry>,
    directorySpeakerId: String?,
    canEdit: Boolean,
    isSaving: Boolean,
    actions: SpeakerRequestsActions,
    focused: Boolean = false,
) {
    // Own frame in the look of SelectableListCard: its intrinsic height clips the second line of wrapped actions.
    val highlight = requestHighlight(open, focused)
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.fillMaxWidth()
            .then(
                highlight.border?.let { glow -> Modifier.shadow(8.dp, shape, ambientColor = glow, spotColor = glow) }
                    ?: Modifier,
            )
            .clip(shape)
            .background(highlight.container ?: NightColors.Surface)
            .border(1.dp, highlight.border ?: NightColors.Border, shape)
            .padding(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
    ) {
        Column(
            Modifier.padding(end = if (canEdit) SIDE_ICONS_WIDTH else 0.dp)
                .heightIn(min = if (canEdit) SIDE_ICONS_MIN_HEIGHT else 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    open.speakerDisplayName ?: stringResource(Res.string.request_no_speaker),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    requestSubtitle(open).resolve(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NightColors.OnBackgroundMuted,
                )
                open.talkLabel?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            RequestSteps(
                open,
                actions.onOpenSlot,
                onRevert = if (canEdit) {
                    { step -> actions.onRevertStep(open, step) }
                } else {
                    null
                },
            )
            if (canEdit) RequestCardActions(open, isSaving, actions)
        }
        if (canEdit) RequestSideIcons(open, contactEntries, directorySpeakerId, isSaving, actions)
    }
}

private val SIDE_ICONS_WIDTH = 48.dp

// Two icons on top, a gap and delete at the bottom.
private val SIDE_ICONS_MIN_HEIGHT = 160.dp

/**
 * Speaker details and message menu at the top right, delete at the bottom: stacked on the right edge, with delete
 * kept apart so it is not tapped by mistake. Deleting still asks first.
 */
@Composable
private fun BoxScope.RequestSideIcons(
    open: OpenRequest,
    contactEntries: List<ContactMenuEntry>,
    directorySpeakerId: String?,
    isSaving: Boolean,
    actions: SpeakerRequestsActions,
) {
    Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.CenterHorizontally) {
        directorySpeakerId?.let { id ->
            IconButton(onClick = { actions.onOpenSpeaker(id) }, enabled = !isSaving, modifier = Modifier.size(44.dp)) {
                Icon(
                    speakerProfileIcon,
                    contentDescription = stringResource(Res.string.request_edit_speaker),
                    tint = NightColors.Lavender,
                )
            }
        }
        if (contactEntries.isNotEmpty()) {
            SpeakerContactButton(contactEntries, plain = true) { actions.onContactLaunched(open, it) }
        }
    }
    IconButton(
        onClick = { actions.onAskDecline(open) },
        enabled = !isSaving,
        modifier = Modifier.align(Alignment.BottomEnd).size(44.dp),
    ) {
        Icon(
            deleteOutlineIcon,
            contentDescription = stringResource(Res.string.request_delete),
            tint = NightColors.Coral,
        )
    }
}

@Composable
private fun RequestCardActions(open: OpenRequest, isSaving: Boolean, actions: SpeakerRequestsActions) {
    val primary = primaryAction(open)
    // Every action carries a label; on a narrow card the row wraps.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CardAction(
            stringResource(Res.string.request_add_contact),
            summarizeIcon,
            !isSaving,
            primary == RequestAction.CONTACT,
        ) {
            actions.onContact(open)
        }
        val slot = open.slot
        if (slot != null) {
            CardAction(
                stringResource(Res.string.request_accept),
                checkIcon,
                !isSaving,
                primary == RequestAction.ACCEPT,
            ) {
                actions.onAccept(open)
            }
            CardAction(stringResource(Res.string.request_to_slot), todayIcon, enabled = true, isPrimary = false) {
                actions.onOpenSlot(slot.date)
            }
        } else {
            CardAction(
                stringResource(Res.string.request_assign_day),
                todayIcon,
                !isSaving,
                primary == RequestAction.ASSIGN,
            ) { actions.onAssign(open) }
        }
        if (open.isDeferred) {
            CardAction(
                stringResource(Res.string.request_resume),
                checkIcon,
                !isSaving,
                primary == RequestAction.RESUME,
            ) { actions.onResume(open) }
        } else {
            CardAction(stringResource(Res.string.request_defer), pauseIcon, !isSaving, isPrimary = false) {
                actions.onAskDefer(open)
            }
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

@ThemePreviews
@Composable
private fun RequestCardDeferredPreview() = PreviewThemeWrapper {
    RequestCard(
        previewCardRequest.copy(
            request = previewCardRequest.request.copy(
                deferredOn = LocalDate(2026, 12, 28),
                remindOn = LocalDate(2027, 6, 1),
                note = "Ab Sommer wieder",
            ),
        ),
        emptyList(),
        directorySpeakerId = null,
        canEdit = true,
        isSaving = false,
        actions = SpeakerRequestsActions(),
    )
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
            listOf(ContactMenuEntry(Res.string.contact_kind_email, "mailto:martin@example.org", ContactKind.EMAIL)),
            directorySpeakerId = "m1",
            canEdit = true,
            isSaving = false,
            actions = SpeakerRequestsActions(),
        )
        // After a jump from the schedule; a card with a date offers "Zum Termin".
        RequestCard(
            previewCardRequest.copy(slot = TalkSlot(LocalDate(2027, 1, 10), LocalTime(10, 0), requestId = "r1")),
            emptyList(),
            directorySpeakerId = null,
            canEdit = true,
            isSaving = false,
            actions = SpeakerRequestsActions(),
            focused = true,
        )
        // Helper view: no header icons and no actions.
        RequestCard(previewCardRequest, emptyList(), null, canEdit = false, isSaving = false, SpeakerRequestsActions())
    }
}
