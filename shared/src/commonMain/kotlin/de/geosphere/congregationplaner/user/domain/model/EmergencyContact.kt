package de.geosphere.congregationplaner.user.domain.model

/**
 * Ein Notfallkontakt mit bis zu [MemberProfile.MAX_PHONES_PER_CONTACT] Telefonnummern; [relation] ist optional.
 * [city] ist der eingetragene Ort; beim Speichern wird ein leerer Ort durch [areaName] ersetzt.
 */
data class EmergencyContact(
    val name: String = "",
    val relation: String = "",
    val phones: List<String> = listOf(""),
    val city: String = "",
) {
    /** Der Vorschlag für den Ort: der Ortsnetzname zur ersten Festnetznummer (Vorwahlverzeichnis), sonst `null`. */
    val areaName: String? get() = phones.firstNotNullOfOrNull { phone -> areaName(phone) }
}
