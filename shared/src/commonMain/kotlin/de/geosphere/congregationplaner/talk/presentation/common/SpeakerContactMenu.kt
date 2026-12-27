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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_call_mobile
import congregationplaner.shared.generated.resources.contact_contact
import congregationplaner.shared.generated.resources.contact_kind_email
import congregationplaner.shared.generated.resources.contact_kind_whatsapp
import congregationplaner.shared.generated.resources.contact_message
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
import org.jetbrains.compose.resources.stringResource

/**
 * The name of a speaker; with [entries] a contact button is right-aligned next to it (like the delete button of the
 * card), which opens a menu with call, WhatsApp and e-mail. After opening a link [onLaunched] reports the kind of
 * contact. Without [entries] it is just the name.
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

/** The contact button alone (e.g. on the right in a card above delete); opens the menu with the [entries]. */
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
                Icon(
                    chatBubbleIcon,
                    contentDescription = stringResource(Res.string.contact_message),
                    tint = NightColors.Lavender,
                )
            }
        } else {
            // Filled instead of just an icon so that it is recognisable as a button; colour like the call actions when
            // swiping.
            FilledTonalIconButton(
                onClick = { expanded = true },
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = StatusTone.Sky.container,
                    contentColor = StatusTone.Sky.content,
                ),
            ) {
                Icon(contactPhoneIcon, contentDescription = stringResource(Res.string.contact_contact))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(stringResource(entry.label)) },
                    leadingIcon = { Icon(entry.kind.icon, contentDescription = null) },
                    onClick = {
                        expanded = false
                        // Without a phone, WhatsApp or mail app the link is rejected; then nothing happens.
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
                ContactMenuEntry(Res.string.contact_call_mobile, "tel:+491701234567", ContactKind.CALL),
                ContactMenuEntry(Res.string.contact_kind_whatsapp, "https://wa.me/491701234567", ContactKind.WHATSAPP),
                ContactMenuEntry(Res.string.contact_kind_email, "mailto:max@example.org", ContactKind.EMAIL),
            ),
        )
        SpeakerContactMenu("Gast (Hamburg)", emptyList())
        // Request cards use the outlined speech bubble.
        SpeakerContactButton(
            listOf(ContactMenuEntry(Res.string.contact_kind_email, "mailto:max@example.org", ContactKind.EMAIL)),
            plain = true,
        )
    }
}
