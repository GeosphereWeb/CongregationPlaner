package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.data.createWhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.user.presentation.contact.whatsAppIcon

/**
 * WhatsApp an der Terminkarte (Desktop, wo man nicht wischt): öffnet WhatsApp mit der ausgefüllten Vorlage. Bei nur
 * einer Vorlage sofort, bei mehreren über ein Menü. Senden tut der Nutzer selbst in WhatsApp. Liegt eine Kalenderdatei
 * in der Zwischenablage, steht der Hinweis zum Einfügen darunter, bis der Knopf wieder gedrückt wird.
 */
@Composable
internal fun WhatsAppTemplateButton(messages: List<WhatsAppMessage>) {
    val uriHandler = LocalUriHandler.current
    val attachmentSender = remember { createWhatsAppAttachmentSender() }
    var showPasteHint by remember { mutableStateOf(false) }
    // Ohne WhatsApp und ohne Browser wird der Link abgelehnt; dann passiert nichts.
    val send: (WhatsAppMessage) -> Unit = { message ->
        showPasteHint = sendWhatsApp(message, attachmentSender) { runCatching { uriHandler.openUri(it) } }
    }
    WhatsAppTemplateButtonContent(messages, showPasteHint, onSend = send, onPressed = { showPasteHint = false })
}

/** Knopf, Vorlagenmenü und Hinweis ohne Plattform-Abhängigkeit, damit die Preview alle Zustände zeigt. */
@Composable
private fun WhatsAppTemplateButtonContent(
    messages: List<WhatsAppMessage>,
    showPasteHint: Boolean,
    onSend: (WhatsAppMessage) -> Unit,
    onPressed: () -> Unit = {},
) {
    var choosing by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.End) {
        Box {
            FilledTonalIconButton(
                onClick = {
                    onPressed()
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
        }
        if (showPasteHint) {
            Text(
                PASTE_CALENDAR_HINT,
                style = MaterialTheme.typography.bodySmall,
                color = StatusTone.Mint.content,
                modifier = Modifier.padding(top = 4.dp),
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
