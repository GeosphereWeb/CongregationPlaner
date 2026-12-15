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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.user.presentation.contact.whatsAppIcon

/**
 * WhatsApp an der Terminkarte (Desktop, wo man nicht wischt): öffnet WhatsApp mit der ausgefüllten Vorlage. Bei nur
 * einer Vorlage sofort, bei mehreren über ein Menü. Senden tut der Nutzer selbst in WhatsApp.
 */
@Composable
internal fun WhatsAppTemplateButton(messages: List<WhatsAppMessage>) {
    val uriHandler = LocalUriHandler.current
    var choosing by remember { mutableStateOf(false) }
    // Ohne WhatsApp und ohne Browser wird der Link abgelehnt; dann passiert nichts.
    val open: (WhatsAppMessage) -> Unit = { runCatching { uriHandler.openUri(it.uri) } }
    Box {
        FilledTonalIconButton(
            onClick = { if (messages.size == 1) open(messages.first()) else choosing = true },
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
                        open(message)
                    },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun WhatsAppTemplateButtonPreview() = PreviewThemeWrapper {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WhatsAppTemplateButton(listOf(WhatsAppMessage("Anfrage", "https://wa.me/491701234567?text=Hallo")))
        WhatsAppTemplateButton(
            listOf(
                WhatsAppMessage("Anfrage", "https://wa.me/491701234567?text=Hallo"),
                WhatsAppMessage("Erinnerung", "https://wa.me/491701234567?text=Erinnerung"),
            ),
        )
    }
}
