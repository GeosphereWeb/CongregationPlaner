package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_call_landline
import congregationplaner.shared.generated.resources.planning_call_mobile
import congregationplaner.shared.generated.resources.planning_choose_template
import de.geosphere.congregationplaner.talk.data.createWhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.list.SwipeActionButton
import de.geosphere.congregationplaner.ui.list.SwipeableItemWithActions
import de.geosphere.congregationplaner.user.presentation.contact.callIcon
import de.geosphere.congregationplaner.user.presentation.contact.smartphoneIcon
import de.geosphere.congregationplaner.user.presentation.contact.whatsAppIcon
import org.jetbrains.compose.resources.stringResource
private const val WHATSAPP_LABEL = "WhatsApp"

/**
 * A slot of the list with actions for the speaker behind it: swiping right shows an icon each for mobile and landline
 * (if the number exists), swiping left shows WhatsApp. [whatsAppMessages] are the filled templates: a tap opens the
 * first (the default), a long press offers all of them. Without [contact] (no speaker, no number or no permission) and
 * towards a side without action the slot cannot be swiped. For TalkBack the same actions are available in the action
 * list.
 */
@Composable
internal fun SwipeableSlotItem(
    contact: SpeakerContact?,
    whatsAppMessages: List<WhatsAppMessage>,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (contact == null) {
        Box(modifier) { content() }
        return
    }
    val uriHandler = LocalUriHandler.current
    // A system without a phone or WhatsApp app rejects the link; then nothing happens.
    val open: (String) -> Unit = { uri ->
        onRevealedChange(false)
        runCatching { uriHandler.openUri(uri) }
    }
    val attachmentSender = remember { createWhatsAppAttachmentSender() }
    val sendMessage: (WhatsAppMessage) -> Unit = { sendWhatsApp(it, attachmentSender, open) }
    val mobileLabel = stringResource(Res.string.planning_call_mobile)
    val landlineLabel = stringResource(Res.string.planning_call_landline)
    val accessibilityActions = listOfNotNull(
        accessibilityAction(mobileLabel, contact.mobileCallUri, open),
        accessibilityAction(landlineLabel, contact.landlineCallUri, open),
    ) + whatsAppMessages.map { message ->
        CustomAccessibilityAction("$WHATSAPP_LABEL: ${message.name}") {
            sendMessage(message)
            true
        }
    }
    SwipeableItemWithActions(
        isRevealed = revealed,
        onRevealedChange = onRevealedChange,
        modifier = modifier.semantics { customActions = accessibilityActions },
        startActions = if (contact.isReachable) ({ CallActions(contact, open) }) else null,
        endActions = whatsAppMessages.takeIf {
            it.isNotEmpty()
        }?.let { messages -> { WhatsAppAction(messages, sendMessage) } },
        content = content,
    )
}

private fun accessibilityAction(label: String, uri: String?, open: (String) -> Unit): CustomAccessibilityAction? =
    uri?.let {
        CustomAccessibilityAction(label) {
            open(it)
            true
        }
    }

/** Swiped right: call the mobile and, if present, the landline. */
@Composable
private fun RowScope.CallActions(contact: SpeakerContact, onOpen: (String) -> Unit) {
    contact.mobileCallUri?.let { uri ->
        SwipeActionButton(smartphoneIcon, stringResource(Res.string.planning_call_mobile), StatusTone.Sky, onClick = {
            onOpen(uri)
        })
    }
    contact.landlineCallUri?.let { uri ->
        SwipeActionButton(callIcon, stringResource(Res.string.planning_call_landline), StatusTone.Sky, onClick = {
            onOpen(uri)
        })
    }
}

/** Swiped left: WhatsApp with the default template; a long press shows all templates. */
@Composable
private fun RowScope.WhatsAppAction(messages: List<WhatsAppMessage>, onSend: (WhatsAppMessage) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    Box {
        SwipeActionButton(
            whatsAppIcon,
            "$WHATSAPP_LABEL: ${messages.first().name}",
            StatusTone.Mint,
            onClick = { onSend(messages.first()) },
            onLongClick = { choosing = true }.takeIf { messages.size > 1 },
            longClickLabel = stringResource(Res.string.planning_choose_template),
        )
        DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
            messages.forEach { message ->
                DropdownMenuItem(
                    text = { Text(message.name) },
                    onClick = {
                        choosing = false
                        onSend(message)
                    },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SwipeableSlotItemPreview() = NightPreviewWrapper {
    Column {
        SwipeableSlotItem(
            contact = SpeakerContact(mobilePhone = "0170 1234567", landlinePhone = "089 123456"),
            whatsAppMessages = listOf(
                WhatsAppMessage("Anfrage", "https://wa.me/491701234567?text=Hallo"),
                WhatsAppMessage("Erinnerung", "https://wa.me/491701234567?text=Erinnerung"),
            ),
            revealed = true,
            onRevealedChange = {},
        ) {
            Text("Handy und Festnetz: nach rechts, WhatsApp: nach links", Modifier.fillMaxWidth().padding(16.dp))
        }
        SwipeableSlotItem(
            contact = SpeakerContact(landlinePhone = "089 123456"),
            whatsAppMessages = emptyList(),
            revealed = false,
            onRevealedChange = {},
        ) {
            Text("Nur Festnetz: nur nach rechts", Modifier.fillMaxWidth().padding(16.dp))
        }
    }
}
