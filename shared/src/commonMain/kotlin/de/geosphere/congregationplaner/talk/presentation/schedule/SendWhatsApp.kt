package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_paste_hint
import de.geosphere.congregationplaner.talk.data.SendOutcome
import de.geosphere.congregationplaner.talk.data.WhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage

/**
 * Opens WhatsApp for [message]: without calendar file as before via the link, with file via the [sender]; if the file
 * does not go along (or the [sender] fails), the link at least opens the text. `true` means: the hint about pasting
 * from
 * the clipboard should appear.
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

/** The hint on the desktop when the calendar file is on the clipboard. */
internal val PASTE_CALENDAR_HINT = Res.string.planning_paste_hint
