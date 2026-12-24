package de.geosphere.congregationplaner.user.presentation.servicegroup

import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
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

/** „Ansprechpartner · Helfer“; [isHead] is `null` for a person listed without family. */
internal fun memberPlace(member: AppUser, isHead: Boolean?): String? =
    listOfNotNull(isHead?.let { familyRole(member, it) }, member.profile.serviceGroupRole?.label)
        .joinToString(" · ")
        .ifEmpty { null }

/** The recorded contact data of [member], one line each. */
internal fun memberDetails(member: AppUser): List<String> {
    val profile = member.profile
    val place = listOf(profile.postalCode, profile.city).joinNotBlank(" ")
    val address = listOf(profile.street, place).joinNotBlank(", ")
    val lines = listOfNotNull(
        profile.mobilePhone.ifBlank { null }?.let { "Handy: $it" },
        profile.landlinePhone.ifBlank { null }?.let { "Festnetz: $it" },
    ) + member.allEmails.map { "E-Mail: $it" } +
        listOfNotNull(address.ifBlank { null }?.let { "Anschrift: $it" }) +
        profile.emergencyContacts.map { "Notfallkontakt: ${it.toLine()}" }
    return lines.ifEmpty { listOf("Keine Kontaktdaten hinterlegt.") }
}

private fun EmergencyContact.toLine(): String {
    val about = listOf(relation, city).joinNotBlank(", ")
    val person = if (about.isEmpty()) name else "$name ($about)"
    return listOf(person, phones.joinNotBlank(", ")).joinNotBlank(": ")
}

private fun List<String>.joinNotBlank(separator: String): String = filter(String::isNotBlank).joinToString(separator)
