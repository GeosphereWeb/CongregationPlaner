package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage

// shortcut: iOS sends only the text for now, upgrade when iOS is developed actively.
actual fun createWhatsAppAttachmentSender(): WhatsAppAttachmentSender = object : WhatsAppAttachmentSender {
    override fun send(message: WhatsAppMessage): SendOutcome = SendOutcome.OPEN_LINK
}
