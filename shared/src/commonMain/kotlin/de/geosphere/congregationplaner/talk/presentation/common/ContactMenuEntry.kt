package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact

/** An entry in the contact menu on the speaker name: [uri] opens phone, WhatsApp or mail; [kind] for the log. */
internal data class ContactMenuEntry(val label: String, val uri: String, val kind: ContactKind)

/**
 * The entries of the contact menu in fixed order: mobile, landline, WhatsApp, e-mail. Without [includeCalls] (desktop)
 * the calls are missing. Empty if the speaker cannot be reached in any way.
 */
internal fun contactMenuEntries(contact: SpeakerContact?, includeCalls: Boolean): List<ContactMenuEntry> {
    if (contact == null) return emptyList()
    val calls = if (includeCalls) {
        listOfNotNull(
            contact.mobileCallUri?.let { ContactMenuEntry("Handy anrufen", it, ContactKind.CALL) },
            contact.landlineCallUri?.let { ContactMenuEntry("Festnetz anrufen", it, ContactKind.CALL) },
        )
    } else {
        emptyList()
    }
    val whatsApp = listOfNotNull(contact.whatsAppUri?.let { ContactMenuEntry("WhatsApp", it, ContactKind.WHATSAPP) })
    val mail = listOfNotNull(contact.mailUri?.let { ContactMenuEntry("E-Mail", it, ContactKind.EMAIL) })
    return calls + whatsApp + mail
}
