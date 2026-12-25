package de.geosphere.congregationplaner.user.domain.model

/**
 * An emergency contact with up to [MemberProfile.MAX_PHONES_PER_CONTACT] phone numbers; [relation] is optional.
 * [city] is the entered place; on saving, an empty place is replaced by [areaName].
 */
data class EmergencyContact(
    val name: String = "",
    val relation: String = "",
    val phones: List<String> = listOf(""),
    val city: String = "",
) {
    /**
     * The suggestion for the place: the local network name of the first landline number (area code directory),
     * otherwise
     * `null`.
     */
    val areaName: String? get() = phones.firstNotNullOfOrNull { phone -> areaName(phone) }
}
