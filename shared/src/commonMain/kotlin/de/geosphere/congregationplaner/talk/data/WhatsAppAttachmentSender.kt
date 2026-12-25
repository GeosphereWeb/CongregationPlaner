package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage

/** What remains to be done after handing over a message with a calendar file. */
enum class SendOutcome {
    /** Text and file are with WhatsApp (or in the share sheet). */
    SENT,

    /** The file did not go along; the `wa.me` link opens WhatsApp with the text only. */
    OPEN_LINK,

    /** The file is on the clipboard; the link opens the chat, the user pastes it with Ctrl+V. */
    OPEN_LINK_WITH_PASTE_HINT,
}

/** Hands a message including a calendar file to WhatsApp as far as the platform allows (ADR-0052). */
interface WhatsAppAttachmentSender {
    fun send(message: WhatsAppMessage): SendOutcome
}

expect fun createWhatsAppAttachmentSender(): WhatsAppAttachmentSender
