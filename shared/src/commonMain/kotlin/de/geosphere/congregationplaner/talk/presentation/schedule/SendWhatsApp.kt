package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.data.SendOutcome
import de.geosphere.congregationplaner.talk.data.WhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage

/**
 * Öffnet WhatsApp für [message]: ohne Kalenderdatei wie bisher über den Link, mit Datei über den [sender]; geht die
 * Datei nicht mit (oder scheitert der [sender]), öffnet der Link wenigstens den Text. `true` heißt: der Hinweis zum
 * Einfügen aus der Zwischenablage soll erscheinen.
 */
internal fun sendWhatsApp(
    message: WhatsAppMessage,
    sender: WhatsAppAttachmentSender,
    openLink: (String) -> Unit,
): Boolean {
    if (message.calendar == null) {
        openLink(message.uri)
        return false
    }
    val outcome = runCatching { sender.send(message) }.getOrDefault(SendOutcome.OPEN_LINK)
    if (outcome != SendOutcome.SENT) openLink(message.uri)
    return outcome == SendOutcome.OPEN_LINK_WITH_PASTE_HINT
}

/** Der Hinweis am Desktop, wenn die Kalenderdatei in der Zwischenablage liegt. */
internal const val PASTE_CALENDAR_HINT = "Kalenderdatei kopiert – im Chat mit Strg+V einfügen"
