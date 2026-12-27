package de.geosphere.congregationplaner.talk.presentation.common

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_call_landline
import congregationplaner.shared.generated.resources.contact_call_mobile
import congregationplaner.shared.generated.resources.contact_kind_email
import congregationplaner.shared.generated.resources.contact_kind_whatsapp
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import org.jetbrains.compose.resources.StringResource

/** An entry in the contact menu on the speaker name: [uri] opens phone, WhatsApp or mail; [kind] for the log. */
internal data class ContactMenuEntry(val label: StringResource, val uri: String, val kind: ContactKind)

/**
 * The entries of the contact menu in fixed order: mobile, landline, WhatsApp, e-mail. Without [includeCalls] (desktop)
 * the calls are missing. Empty if the speaker cannot be reached in any way.
 */
internal fun contactMenuEntries(contact: SpeakerContact?, includeCalls: Boolean): List<ContactMenuEntry> {
    if (contact == null) return emptyList()
    val calls = if (includeCalls) {
        listOfNotNull(
            contact.mobileCallUri?.let { ContactMenuEntry(Res.string.contact_call_mobile, it, ContactKind.CALL) },
            contact.landlineCallUri?.let { ContactMenuEntry(Res.string.contact_call_landline, it, ContactKind.CALL) },
        )
    } else {
        emptyList()
    }
    val whatsApp =
        listOfNotNull(
            contact.whatsAppUri?.let {
                ContactMenuEntry(Res.string.contact_kind_whatsapp, it, ContactKind.WHATSAPP)
            },
        )
    val mail =
        listOfNotNull(contact.mailUri?.let { ContactMenuEntry(Res.string.contact_kind_email, it, ContactKind.EMAIL) })
    return calls + whatsApp + mail
}
