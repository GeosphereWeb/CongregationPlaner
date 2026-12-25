package de.geosphere.congregationplaner.user.domain.model

/**
 * Personal data of a member in the member document (ADR-0016). The member maintains the contact data (names, phone,
 * e-mail, address, emergency contacts), the congregation admin maintains everything; the member, the admins and the
 * planners may read it. The field names correspond to the Firestore fields.
 *
 * @param gender `null` while the admin has not maintained it yet (e.g. after self-registration). Brother and sister are
 *   not stored: they follow from [gender] and [baptized] (ADR-0031).
 * @param appointment Only brothers can have an appointment, see [canHaveAppointment].
 * @param isSpeaker `true` for public speakers; such members can be chosen in the talk planning. Only ministerial
 *   servants and elders can be speakers, see [canBeSpeaker].
 * @param talkNumbers Numbers of the talks the speaker gives (empty = unknown); only with [isSpeaker].
 * @param familyHeadId The family head the member belongs to (ADR-0032); `null` without family and for the head
 *   themselves. The family head is whoever is named here by other members.
 * @param relationToHead The relation to the head; only with [familyHeadId].
 * @param serviceGroupId The field service group of the member (ADR-0055); `null` without a group.
 * @param serviceGroupRole The duty in the service group; only with a group, see [allowedServiceGroupRoles].
 */
data class MemberProfile(
    val lastName: String = "",
    val firstName: String = "",
    val gender: Gender? = null,
    val baptized: Boolean = false,
    val appointment: Appointment = Appointment.NONE,
    val mobilePhone: String = "",
    val landlinePhone: String = "",
    val isSpeaker: Boolean = false,
    val emails: List<String> = emptyList(),
    val street: String = "",
    val postalCode: String = "",
    val city: String = "",
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val talkNumbers: List<Int> = emptyList(),
    val familyHeadId: String? = null,
    val relationToHead: FamilyRelation? = null,
    val serviceGroupId: String? = null,
    val serviceGroupRole: ServiceGroupRole? = null,
) {
    val fullName: String get() = listOf(firstName, lastName).filter(String::isNotBlank).joinToString(" ")

    /** A baptized male member. */
    val isBrother: Boolean get() = gender == Gender.MALE && baptized

    /** A baptized female member. */
    val isSister: Boolean get() = gender == Gender.FEMALE && baptized

    val canHaveAppointment: Boolean get() = isBrother

    /** Chairmen come from the elders and ministerial servants, see [canHaveAppointment]. */
    val canBeChairman: Boolean get() = canHaveAppointment && appointment != Appointment.NONE

    /** Speakers, like chairmen, come from the elders and ministerial servants. */
    val canBeSpeaker: Boolean get() = canBeChairman

    /** Group leaders are elders and ministerial servants, assistants all baptized brothers; without a group no duty. */
    val allowedServiceGroupRoles: Set<ServiceGroupRole>
        get() = when {
            serviceGroupId == null || !isBrother -> emptySet()
            appointment == Appointment.NONE -> setOf(ServiceGroupRole.ASSISTANT)
            else -> ServiceGroupRole.entries.toSet()
        }

    /**
     * Changes the service group; the duty applies only in the previous one because it gives read access to the group.
     */
    fun withServiceGroup(id: String?): MemberProfile =
        copy(serviceGroupId = id, serviceGroupRole = serviceGroupRole.takeIf { id == serviceGroupId })

    /** Takes over the fields the member maintains themselves from [form]; the admin's data stays. */
    fun withOwnFieldsOf(form: MemberProfile): MemberProfile = copy(
        lastName = form.lastName,
        firstName = form.firstName,
        mobilePhone = form.mobilePhone,
        landlinePhone = form.landlinePhone,
        emails = form.emails,
        street = form.street,
        postalCode = form.postalCode,
        city = form.city,
        emergencyContacts = form.emergencyContacts,
    )

    /**
     * Only brothers have an appointment, without an appointment there is no speaker; without a speaker no talks. A
     * relation
     * exists only to a head; whoever is assigned to one is "Sonstige" at first. A duty in the service group is dropped
     * without group or prerequisite.
     */
    fun normalized(): MemberProfile {
        val speaker = isSpeaker && canBeSpeaker
        val head = familyHeadId?.takeIf(String::isNotBlank)
        return copy(
            appointment = if (canHaveAppointment) appointment else Appointment.NONE,
            isSpeaker = speaker,
            talkNumbers = if (speaker) talkNumbers.distinct().sorted() else emptyList(),
            familyHeadId = head,
            relationToHead = head?.let { relationToHead ?: FamilyRelation.OTHER },
            serviceGroupId = serviceGroupId?.takeIf(String::isNotBlank),
        ).run { copy(serviceGroupRole = serviceGroupRole?.takeIf { it in allowedServiceGroupRoles }) }
    }

    companion object {
        const val MAX_NAME_LENGTH = 100
        const val MAX_PHONE_LENGTH = 30
        const val MAX_EMAILS = 3
        const val MAX_EMAIL_LENGTH = 254
        const val MAX_STREET_LENGTH = 100
        const val MAX_POSTAL_CODE_LENGTH = 10
        const val MAX_CITY_LENGTH = 100
        const val MAX_CONTACT_NAME_LENGTH = 100
        const val MAX_RELATION_LENGTH = 50
        const val MAX_EMERGENCY_CONTACTS = 5
        const val MAX_PHONES_PER_CONTACT = 3

        /** As in the speaker directory: at most 200 talks with numbers from 1 to 9999. */
        const val MAX_TALKS = 200
        const val MAX_TALK_NUMBER = 9999

        /** Digits, blanks and the usual separators; corresponds to the check in the security rules. */
        private val PHONE_PATTERN = Regex("^[0-9+ ()/-]*$")

        fun isValidPhone(phone: String): Boolean = phone.length <= MAX_PHONE_LENGTH && PHONE_PATTERN.matches(phone)

        /** Rough check as in the security rules: something@something.something, without blanks. */
        private val EMAIL_PATTERN = Regex("^[^@ ]+@[^@ ]+[.][^@ ]+$")

        fun isValidEmail(email: String): Boolean = email.length <= MAX_EMAIL_LENGTH && EMAIL_PATTERN.matches(email)
    }
}

/**
 * Splits the auth display name ("first name last name") at the last blank: "Anna Maria Müller" gives the first name
 * "Anna Maria" and the last name "Müller". A single word is the first name. Both can be corrected in the profile.
 */
fun String?.toNameProfile(): MemberProfile {
    val name = this?.trim().orEmpty()
    val split = name.lastIndexOf(' ')
    return if (split < 0) {
        MemberProfile(firstName = name.take(MemberProfile.MAX_NAME_LENGTH))
    } else {
        MemberProfile(
            firstName = name.substring(0, split).trim().take(MemberProfile.MAX_NAME_LENGTH),
            lastName = name.substring(split + 1).trim().take(MemberProfile.MAX_NAME_LENGTH),
        )
    }
}

/** Values of the Firestore field `gender`. */
enum class Gender(val label: String) {
    MALE("Männlich"),
    FEMALE("Weiblich"),
    ;

    companion object {
        fun fromValue(value: String?): Gender? = entries.firstOrNull { it.name == value }
    }
}

/** Values of the Firestore field `appointment`. */
enum class Appointment(val label: String) {
    NONE("Kein Dienstamt"),
    MINISTERIAL_SERVANT("Dienstamtgehilfe"),
    ELDER("Ältester"),
    ;

    companion object {
        /** Unknown values are deliberately mapped to [NONE]. */
        fun fromValue(value: String?): Appointment = entries.firstOrNull { it.name == value } ?: NONE
    }
}

/** Domain errors when maintaining the member data; the messages are shown directly in the UI. */
sealed class MemberProfileException(message: String) : Exception(message) {
    class NotAllowed : MemberProfileException("Dafür fehlt dir die Berechtigung.")

    class MissingName : MemberProfileException("Bitte gib Vor- und Familiennamen ein.")

    class NameTooLong :
        MemberProfileException(
            "Vor- und Familienname dürfen höchstens ${MemberProfile.MAX_NAME_LENGTH} Zeichen lang sein.",
        )

    class AppointmentNotAllowed : MemberProfileException("Ein Dienstamt ist nur bei getauften Brüdern möglich.")

    class SpeakerNotAllowed : MemberProfileException("Ein Redner kann nur ein Dienstamtgehilfe oder Ältester sein.")

    class InvalidPhone :
        MemberProfileException(
            "Telefonnummern dürfen nur Ziffern, Leerzeichen und + ( ) / - enthalten " +
                "(max. ${MemberProfile.MAX_PHONE_LENGTH} Zeichen).",
        )

    class InvalidTalks :
        MemberProfileException(
            "Vortragsnummern: höchstens ${MemberProfile.MAX_TALKS} Nummern " +
                "von 1 bis ${MemberProfile.MAX_TALK_NUMBER}, nur bei Rednern.",
        )

    class InvalidFamily :
        MemberProfileException(
            "Familienoberhaupt kann nur ein anderes Mitglied ohne eigenes Oberhaupt sein; " +
                "ein Familienoberhaupt hat selbst keines.",
        )

    class InvalidEmail : MemberProfileException("Bitte gib gültige E-Mail-Adressen ein (z. B. name@beispiel.de).")

    class TooManyEmails :
        MemberProfileException("Es sind höchstens ${MemberProfile.MAX_EMAILS} zusätzliche E-Mail-Adressen möglich.")

    class AddressTooLong :
        MemberProfileException(
            "Straße und Ort dürfen höchstens ${MemberProfile.MAX_STREET_LENGTH} Zeichen, die Postleitzahl " +
                "höchstens ${MemberProfile.MAX_POSTAL_CODE_LENGTH} Zeichen lang sein.",
        )

    class TooManyContacts :
        MemberProfileException("Es sind höchstens ${MemberProfile.MAX_EMERGENCY_CONTACTS} Notfallkontakte möglich.")

    class IncompleteContact :
        MemberProfileException("Jeder Notfallkontakt braucht einen Namen und mindestens eine Telefonnummer.")

    class TooManyPhones :
        MemberProfileException(
            "Ein Notfallkontakt hat höchstens ${MemberProfile.MAX_PHONES_PER_CONTACT} Telefonnummern.",
        )

    class InvalidContact :
        MemberProfileException(
            "Name höchstens ${MemberProfile.MAX_CONTACT_NAME_LENGTH}, Beziehung höchstens " +
                "${MemberProfile.MAX_RELATION_LENGTH} Zeichen; die Telefonnummer nur Ziffern, Leerzeichen " +
                "und + ( ) / - (höchstens ${MemberProfile.MAX_PHONE_LENGTH} Zeichen).",
        )

    class AccessWithoutAccount :
        MemberProfileException(
            "Personen ohne Konto können nicht freigegeben werden und haben keine Rolle oder Berechtigungen.",
        )
}
