package de.geosphere.congregationplaner.user.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.group_error_duplicate
import congregationplaner.shared.generated.resources.group_error_leader
import congregationplaner.shared.generated.resources.group_error_name
import congregationplaner.shared.generated.resources.group_error_role
import congregationplaner.shared.generated.resources.member_details_save_failed
import congregationplaner.shared.generated.resources.member_error_address
import congregationplaner.shared.generated.resources.member_error_appointment
import congregationplaner.shared.generated.resources.member_error_contact_incomplete
import congregationplaner.shared.generated.resources.member_error_contact_invalid
import congregationplaner.shared.generated.resources.member_error_email
import congregationplaner.shared.generated.resources.member_error_family
import congregationplaner.shared.generated.resources.member_error_missing_name
import congregationplaner.shared.generated.resources.member_error_name_long
import congregationplaner.shared.generated.resources.member_error_no_account
import congregationplaner.shared.generated.resources.member_error_phone
import congregationplaner.shared.generated.resources.member_error_speaker
import congregationplaner.shared.generated.resources.member_error_talks
import congregationplaner.shared.generated.resources.member_error_too_many_contacts
import congregationplaner.shared.generated.resources.member_error_too_many_emails
import congregationplaner.shared.generated.resources.member_error_too_many_phones
import congregationplaner.shared.generated.resources.member_no_permission
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import org.jetbrains.compose.resources.StringResource

/** The translated text of a member or service group error; other failures keep their message or get [fallback]. */
internal fun Throwable.memberMessage(fallback: StringResource): UiText = when (this) {
    is MemberProfileException -> uiText()
    is ServiceGroupException -> uiText()
    else -> messageOr(fallback)
}

private fun MemberProfileException.uiText(): UiText = when (this) {
    is MemberProfileException.NotAllowed -> UiText(Res.string.member_no_permission)
    is MemberProfileException.MissingName -> UiText(Res.string.member_error_missing_name)
    is MemberProfileException.NameTooLong ->
        UiText(Res.string.member_error_name_long, listOf(MemberProfile.MAX_NAME_LENGTH))
    is MemberProfileException.AppointmentNotAllowed -> UiText(Res.string.member_error_appointment)
    is MemberProfileException.SpeakerNotAllowed -> UiText(Res.string.member_error_speaker)
    is MemberProfileException.InvalidPhone ->
        UiText(Res.string.member_error_phone, listOf(MemberProfile.MAX_PHONE_LENGTH))
    is MemberProfileException.InvalidTalks ->
        UiText(Res.string.member_error_talks, listOf(MemberProfile.MAX_TALKS, MemberProfile.MAX_TALK_NUMBER))
    is MemberProfileException.InvalidFamily -> UiText(Res.string.member_error_family)
    is MemberProfileException.AccessWithoutAccount -> UiText(Res.string.member_error_no_account)
    else -> contactText()
}

/** The errors about e-mail, address and emergency contacts. */
private fun MemberProfileException.contactText(): UiText = when (this) {
    is MemberProfileException.InvalidEmail -> UiText(Res.string.member_error_email)
    is MemberProfileException.TooManyEmails ->
        UiText(Res.string.member_error_too_many_emails, listOf(MemberProfile.MAX_EMAILS))
    is MemberProfileException.AddressTooLong -> UiText(
        Res.string.member_error_address,
        listOf(MemberProfile.MAX_STREET_LENGTH, MemberProfile.MAX_POSTAL_CODE_LENGTH),
    )
    is MemberProfileException.TooManyContacts ->
        UiText(Res.string.member_error_too_many_contacts, listOf(MemberProfile.MAX_EMERGENCY_CONTACTS))
    is MemberProfileException.IncompleteContact -> UiText(Res.string.member_error_contact_incomplete)
    is MemberProfileException.TooManyPhones ->
        UiText(Res.string.member_error_too_many_phones, listOf(MemberProfile.MAX_PHONES_PER_CONTACT))
    is MemberProfileException.InvalidContact -> UiText(
        Res.string.member_error_contact_invalid,
        listOf(
            MemberProfile.MAX_CONTACT_NAME_LENGTH,
            MemberProfile.MAX_RELATION_LENGTH,
            MemberProfile.MAX_PHONE_LENGTH,
        ),
    )
    else -> messageOr(Res.string.member_details_save_failed)
}

private fun ServiceGroupException.uiText(): UiText = when (this) {
    is ServiceGroupException.NotAllowed -> UiText(Res.string.member_no_permission)
    is ServiceGroupException.InvalidName ->
        UiText(Res.string.group_error_name, listOf(ServiceGroup.MAX_NAME_LENGTH))
    is ServiceGroupException.DuplicateName -> UiText(Res.string.group_error_duplicate)
    is ServiceGroupException.LeaderExists -> UiText(Res.string.group_error_leader, listOf(leader))
    is ServiceGroupException.RoleNotAllowed -> UiText(Res.string.group_error_role)
}
