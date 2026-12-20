package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage

actual fun createWhatsAppAttachmentSender(): WhatsAppAttachmentSender = object : WhatsAppAttachmentSender {
    override fun send(message: WhatsAppMessage): SendOutcome = SendOutcome.OPEN_LINK
}
