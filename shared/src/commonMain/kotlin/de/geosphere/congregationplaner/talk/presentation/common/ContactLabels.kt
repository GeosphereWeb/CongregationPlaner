package de.geosphere.congregationplaner.talk.presentation.common

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_kind_call
import congregationplaner.shared.generated.resources.contact_kind_email
import congregationplaner.shared.generated.resources.contact_kind_in_person
import congregationplaner.shared.generated.resources.contact_kind_whatsapp
import congregationplaner.shared.generated.resources.contact_result_calls_back
import congregationplaner.shared.generated.resources.contact_result_calls_back_inline
import congregationplaner.shared.generated.resources.contact_result_message_sent
import congregationplaner.shared.generated.resources.contact_result_message_sent_inline
import congregationplaner.shared.generated.resources.contact_result_not_reached
import congregationplaner.shared.generated.resources.contact_result_not_reached_inline
import congregationplaner.shared.generated.resources.contact_result_reached
import congregationplaner.shared.generated.resources.contact_result_reached_inline
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import org.jetbrains.compose.resources.StringResource

/** The translated name of a way of contact. */
internal val ContactKind.textRes: StringResource
    get() = when (this) {
        ContactKind.CALL -> Res.string.contact_kind_call
        ContactKind.EMAIL -> Res.string.contact_kind_email
        ContactKind.WHATSAPP -> Res.string.contact_kind_whatsapp
        ContactKind.IN_PERSON -> Res.string.contact_kind_in_person
    }

/** The translated name of a contact result. */
internal val ContactResult.textRes: StringResource
    get() = when (this) {
        ContactResult.REACHED -> Res.string.contact_result_reached
        ContactResult.NOT_REACHED -> Res.string.contact_result_not_reached
        ContactResult.MESSAGE_SENT -> Res.string.contact_result_message_sent
        ContactResult.CALLS_BACK -> Res.string.contact_result_calls_back
    }

/** As [textRes], written for the middle of a line. */
internal val ContactResult.inlineTextRes: StringResource
    get() = when (this) {
        ContactResult.REACHED -> Res.string.contact_result_reached_inline
        ContactResult.NOT_REACHED -> Res.string.contact_result_not_reached_inline
        ContactResult.MESSAGE_SENT -> Res.string.contact_result_message_sent_inline
        ContactResult.CALLS_BACK -> Res.string.contact_result_calls_back_inline
    }
