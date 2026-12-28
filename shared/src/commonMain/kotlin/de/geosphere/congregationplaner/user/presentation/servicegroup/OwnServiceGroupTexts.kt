package de.geosphere.congregationplaner.user.presentation.servicegroup

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_address
import congregationplaner.shared.generated.resources.member_email
import congregationplaner.shared.generated.resources.member_emergency
import congregationplaner.shared.generated.resources.member_landline
import congregationplaner.shared.generated.resources.member_mobile
import congregationplaner.shared.generated.resources.member_no_contact
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.presentation.labelRes
import de.geosphere.congregationplaner.user.presentation.management.familyRole

/** The login address first, then the others, each once. */
private val AppUser.allEmails: List<String>
    get() = (listOfNotNull(email) + profile.emails).filter(String::isNotBlank).distinct()

/** What the contact button of [member] offers. */
internal fun memberContact(member: AppUser): SpeakerContact = SpeakerContact(
    mobilePhone = member.profile.mobilePhone,
    landlinePhone = member.profile.landlinePhone,
    email = member.allEmails.firstOrNull().orEmpty(),
)

/** Place in the family and duty; [isHead] is `null` for a person listed without family. */
internal fun memberPlace(member: AppUser, isHead: Boolean?): List<UiText> = listOfNotNull(
    isHead?.let { familyRole(member, it) },
    member.profile.serviceGroupRole?.let { UiText(it.labelRes) },
)

/** The recorded contact data of [member], one line each. */
internal fun memberDetails(member: AppUser): List<UiText> {
    val profile = member.profile
    val place = listOf(profile.postalCode, profile.city).joinNotBlank(" ")
    val address = listOf(profile.street, place).joinNotBlank(", ")
    val lines = listOfNotNull(
        profile.mobilePhone.ifBlank { null }?.let { UiText(Res.string.member_mobile, listOf(it)) },
        profile.landlinePhone.ifBlank { null }?.let { UiText(Res.string.member_landline, listOf(it)) },
    ) + member.allEmails.map { UiText(Res.string.member_email, listOf(it)) } +
        listOfNotNull(address.ifBlank { null }?.let { UiText(Res.string.member_address, listOf(it)) }) +
        profile.emergencyContacts.map { UiText(Res.string.member_emergency, listOf(it.toLine())) }
    return lines.ifEmpty { listOf(UiText(Res.string.member_no_contact)) }
}

private fun EmergencyContact.toLine(): String {
    val about = listOf(relation, city).joinNotBlank(", ")
    val person = if (about.isEmpty()) name else "$name ($about)"
    return listOf(person, phones.joinNotBlank(", ")).joinNotBlank(": ")
}

private fun List<String>.joinNotBlank(separator: String): String = filter(String::isNotBlank).joinToString(separator)
