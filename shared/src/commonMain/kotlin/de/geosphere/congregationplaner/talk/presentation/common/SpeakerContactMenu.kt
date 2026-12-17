package de.geosphere.congregationplaner.talk.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.user.presentation.contact.callIcon
import de.geosphere.congregationplaner.user.presentation.contact.chatBubbleIcon
import de.geosphere.congregationplaner.user.presentation.contact.contactPhoneIcon
import de.geosphere.congregationplaner.user.presentation.contact.mailIcon
import de.geosphere.congregationplaner.user.presentation.contact.whatsAppIcon

/**
 * Der Name eines Redners; mit [entries] steht rechtsbündig daneben ein Kontakt-Knopf (wie der Lösch-Knopf der Karte),
 * der ein Menü mit Anruf, WhatsApp und E-Mail öffnet. Nach dem Öffnen eines Links meldet [onLaunched] die Art des
 * Kontakts. Ohne [entries] ist es nur der Name.
 */
@Composable
internal fun SpeakerContactMenu(
    name: String,
    entries: List<ContactMenuEntry>,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    onLaunched: (ContactKind) -> Unit = {},
) {
    if (entries.isEmpty()) {
        Text(name, modifier, color = color, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            name,
            Modifier.weight(1f),
            color = color,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SpeakerContactButton(entries, onLaunched = onLaunched)
    }
}

/** Der Kontakt-Knopf allein (z. B. rechts in einer Karte über dem Löschen); öffnet das Menü mit den [entries]. */
@Composable
internal fun SpeakerContactButton(
    entries: List<ContactMenuEntry>,
    plain: Boolean = false,
    onLaunched: (ContactKind) -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        if (plain) {
            // Request cards: an outlined speech bubble next to the other header icons.
            IconButton(onClick = { expanded = true }, modifier = Modifier.size(44.dp)) {
                Icon(chatBubbleIcon, contentDescription = "Nachricht", tint = NightColors.Lavender)
            }
        } else {
            // Gefüllt statt nur ein Symbol, damit er als Knopf erkennbar ist;
            // Farbe wie die Anruf-Aktionen beim Wischen.
            FilledTonalIconButton(
                onClick = { expanded = true },
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = StatusTone.Sky.container,
                    contentColor = StatusTone.Sky.content,
                ),
            ) {
                Icon(contactPhoneIcon, contentDescription = "Kontakt")
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(entry.label) },
                    leadingIcon = { Icon(entry.kind.icon, contentDescription = null) },
                    onClick = {
                        expanded = false
                        // Ohne Telefon-, WhatsApp- oder Mail-App wird der Link abgelehnt; dann passiert nichts.
                        runCatching { uriHandler.openUri(entry.uri) }.onSuccess { onLaunched(entry.kind) }
                    },
                )
            }
        }
    }
}

private val ContactKind.icon: ImageVector
    get() = when (this) {
        ContactKind.WHATSAPP -> whatsAppIcon
        ContactKind.EMAIL -> mailIcon
        else -> callIcon
    }

@ThemePreviews
@Composable
private fun SpeakerContactMenuPreview() = PreviewThemeWrapper {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SpeakerContactMenu(
            "Muster, Max (Nord)",
            listOf(
                ContactMenuEntry("Handy anrufen", "tel:+491701234567", ContactKind.CALL),
                ContactMenuEntry("WhatsApp", "https://wa.me/491701234567", ContactKind.WHATSAPP),
                ContactMenuEntry("E-Mail", "mailto:max@example.org", ContactKind.EMAIL),
            ),
        )
        SpeakerContactMenu("Gast (Hamburg)", emptyList())
        // Request cards use the outlined speech bubble.
        SpeakerContactButton(
            listOf(ContactMenuEntry("E-Mail", "mailto:max@example.org", ContactKind.EMAIL)),
            plain = true,
        )
    }
}
