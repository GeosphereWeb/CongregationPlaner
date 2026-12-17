package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact

/** Ein Eintrag im Kontaktmenü am Rednernamen: [uri] öffnet Telefon, WhatsApp oder Mail; [kind] für das Protokoll. */
internal data class ContactMenuEntry(val label: String, val uri: String, val kind: ContactKind)

/**
 * Die Einträge des Kontaktmenüs in fester Reihenfolge: Handy, Festnetz, WhatsApp, E-Mail. Ohne [includeCalls]
 * (Desktop) fehlen die Anrufe. Leer, wenn sich der Redner auf keinem Weg erreichen lässt.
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
