package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import de.geosphere.congregationplaner.talk.data.WhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.data.createWhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.user.presentation.contact.whatsAppIcon
import org.jetbrains.compose.resources.stringResource

/**
 * WhatsApp on the slot card (desktop, where one does not swipe): opens WhatsApp with the filled template. With only one
 * template immediately, with several via a menu. The user sends it themselves in WhatsApp. If a calendar file is on the
 * clipboard, the hint about pasting hovers below until the user clicks back into the app.
 */
@Composable
internal fun WhatsAppTemplateButton(
    messages: List<WhatsAppMessage>,
    attachmentSender: WhatsAppAttachmentSender = remember { createWhatsAppAttachmentSender() },
) {
    val uriHandler = LocalUriHandler.current
    var showPasteHint by remember { mutableStateOf(false) }
    // Without WhatsApp and without a browser the link is rejected; then nothing happens.
    val send: (WhatsAppMessage) -> Unit = { message ->
        showPasteHint = sendWhatsApp(message, attachmentSender) { runCatching { uriHandler.openUri(it) } }
    }
    WhatsAppTemplateButtonContent(messages, showPasteHint, onSend = send, onHintDismiss = { showPasteHint = false })
}

/** Button, template menu and hint without platform dependency so that the preview shows all states. */
@Composable
private fun WhatsAppTemplateButtonContent(
    messages: List<WhatsAppMessage>,
    showPasteHint: Boolean,
    onSend: (WhatsAppMessage) -> Unit,
    onHintDismiss: () -> Unit = {},
) {
    var choosing by remember { mutableStateOf(false) }
    Box {
        FilledTonalIconButton(
            onClick = {
                onHintDismiss()
                if (messages.size == 1) onSend(messages.first()) else choosing = true
            },
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = StatusTone.Mint.container,
                contentColor = StatusTone.Mint.content,
            ),
        ) {
            Icon(whatsAppIcon, contentDescription = "WhatsApp")
        }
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
        // A popup, because the button sits in a list row: text in the layout would take the width of the row (CP-281).
        // Not focusable, so the click that closes it still reaches what is below.
        DropdownMenu(
            expanded = showPasteHint,
            onDismissRequest = onHintDismiss,
            properties = PopupProperties(focusable = false),
        ) {
            Text(
                stringResource(PASTE_CALENDAR_HINT),
                style = MaterialTheme.typography.bodySmall,
                color = StatusTone.Mint.content,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun WhatsAppTemplateButtonPreview() = PreviewThemeWrapper {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val single = listOf(WhatsAppMessage("Anfrage", "https://wa.me/491701234567?text=Hallo"))
        WhatsAppTemplateButtonContent(single, showPasteHint = false, onSend = {})
        WhatsAppTemplateButtonContent(
            listOf(
                WhatsAppMessage("Anfrage", "https://wa.me/491701234567?text=Hallo"),
                WhatsAppMessage("Erinnerung", "https://wa.me/491701234567?text=Erinnerung"),
            ),
            showPasteHint = false,
            onSend = {},
        )
        WhatsAppTemplateButtonContent(single, showPasteHint = true, onSend = {})
    }
}
