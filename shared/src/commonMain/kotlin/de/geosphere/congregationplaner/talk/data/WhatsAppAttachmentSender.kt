package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage

/** Was nach dem Übergeben einer Nachricht mit Kalenderdatei noch zu tun ist. */
enum class SendOutcome {
    /** Text und Datei sind bei WhatsApp (oder im Teilen-Dialog). */
    SENT,

    /** Die Datei ging nicht mit; der `wa.me`-Link öffnet WhatsApp nur mit dem Text. */
    OPEN_LINK,

    /** Die Datei liegt in der Zwischenablage; der Link öffnet den Chat, der Nutzer fügt sie mit Strg+V ein. */
    OPEN_LINK_WITH_PASTE_HINT,
}

/** Übergibt eine Nachricht samt Kalenderdatei an WhatsApp, so weit die Plattform das erlaubt (ADR-0052). */
interface WhatsAppAttachmentSender {
    fun send(message: WhatsAppMessage): SendOutcome
}

expect fun createWhatsAppAttachmentSender(): WhatsAppAttachmentSender
