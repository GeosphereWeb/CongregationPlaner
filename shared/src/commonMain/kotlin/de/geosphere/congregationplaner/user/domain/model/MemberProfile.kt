package de.geosphere.congregationplaner.user.domain.model

/**
 * Persönliche Angaben eines Mitglieds im Mitgliedsdokument (ADR-0016). Die Kontaktangaben (Namen, Telefon, E-Mail,
 * Adresse, Notfallkontakte) pflegt das Mitglied selbst, alles pflegt der Versammlungsadmin; lesen dürfen sie das
 * Mitglied, die Admins und die Planer. Die Feldnamen entsprechen den Firestore-Feldern.
 *
 * @param gender `null`, solange der Admin die Angabe noch nicht gepflegt hat (z. B. nach der Selbstregistrierung).
 *   Bruder und Schwester werden nicht gespeichert: Sie ergeben sich aus [gender] und [baptized] (ADR-0031).
 * @param appointment Nur Brüder können ein Dienstamt haben, siehe [canHaveAppointment].
 * @param isSpeaker `true` für Vortragsredner; solche Mitglieder können in der Vortragsplanung ausgewählt werden.
 *   Nur Dienstamtgehilfen und Älteste können Redner sein, siehe [canBeSpeaker].
 * @param talkNumbers Nummern der Vorträge, die der Redner hält (leer = unbekannt); nur bei [isSpeaker].
 * @param familyHeadId Das Familienoberhaupt, zu dem das Mitglied gehört (ADR-0032); `null` ohne Familie und beim
 *   Oberhaupt selbst. Familienoberhaupt ist, wer von anderen Mitgliedern hier genannt wird.
 * @param relationToHead Die Beziehung zum Oberhaupt; nur mit [familyHeadId].
 * @param serviceGroupId Die Dienstgruppe des Mitglieds (ADR-0055); `null` ohne Gruppe.
 * @param serviceGroupRole Die Aufgabe in der Dienstgruppe; nur mit Gruppe, siehe [allowedServiceGroupRoles].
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

    /** Ein getauftes männliches Mitglied. */
    val isBrother: Boolean get() = gender == Gender.MALE && baptized

    /** Ein getauftes weibliches Mitglied. */
    val isSister: Boolean get() = gender == Gender.FEMALE && baptized

    val canHaveAppointment: Boolean get() = isBrother

    /** Vorsitzende kommen aus den Ältesten und Dienstamtgehilfen, siehe [canHaveAppointment]. */
    val canBeChairman: Boolean get() = canHaveAppointment && appointment != Appointment.NONE

    /** Redner kommen wie die Vorsitzenden aus den Ältesten und Dienstamtgehilfen. */
    val canBeSpeaker: Boolean get() = canBeChairman

    /** Gruppenleiter sind Älteste und Dienstamtgehilfen, Helfer alle getauften Brüder; ohne Gruppe keine Aufgabe. */
    val allowedServiceGroupRoles: Set<ServiceGroupRole>
        get() = when {
            serviceGroupId == null || !isBrother -> emptySet()
            appointment == Appointment.NONE -> setOf(ServiceGroupRole.ASSISTANT)
            else -> ServiceGroupRole.entries.toSet()
        }

    /** Wechselt die Dienstgruppe; die Aufgabe gilt nur in der bisherigen, weil sie Lesezugriff auf die Gruppe gibt. */
    fun withServiceGroup(id: String?): MemberProfile =
        copy(serviceGroupId = id, serviceGroupRole = serviceGroupRole.takeIf { id == serviceGroupId })

    /** Übernimmt die Felder, die das Mitglied selbst pflegt, aus [form]; die Angaben des Admins bleiben. */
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
     * Nur Brüder haben ein Dienstamt, ohne Dienstamt gibt es keinen Redner; ohne Redner keine Vorträge. Eine Beziehung
     * gibt es nur zu einem Oberhaupt; wer einem zugeordnet wird, ist zunächst „Sonstige“. Eine Aufgabe in der
     * Dienstgruppe entfällt ohne Gruppe oder Voraussetzung.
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

        /** Wie beim Rednerverzeichnis: höchstens 200 Vorträge mit Nummern von 1 bis 9999. */
        const val MAX_TALKS = 200
        const val MAX_TALK_NUMBER = 9999

        /** Ziffern, Leerzeichen und die üblichen Trennzeichen; entspricht der Prüfung in den Security Rules. */
        private val PHONE_PATTERN = Regex("^[0-9+ ()/-]*$")

        fun isValidPhone(phone: String): Boolean = phone.length <= MAX_PHONE_LENGTH && PHONE_PATTERN.matches(phone)

        /** Grobe Prüfung wie in den Security Rules: etwas@etwas.etwas, ohne Leerzeichen. */
        private val EMAIL_PATTERN = Regex("^[^@ ]+@[^@ ]+[.][^@ ]+$")

        fun isValidEmail(email: String): Boolean = email.length <= MAX_EMAIL_LENGTH && EMAIL_PATTERN.matches(email)
    }
}

/**
 * Trennt den Auth-Anzeigenamen („Vorname Nachname“) am letzten Leerzeichen: „Anna Maria Müller“ ergibt den Vornamen
 * „Anna Maria“ und den Nachnamen „Müller“. Ein einzelnes Wort ist der Vorname. Im Profil lässt sich beides korrigieren.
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

/** Werte des Firestore-Felds `gender`. */
enum class Gender(val label: String) {
    MALE("Männlich"),
    FEMALE("Weiblich"),
    ;

    companion object {
        fun fromValue(value: String?): Gender? = entries.firstOrNull { it.name == value }
    }
}

/** Werte des Firestore-Felds `appointment`. */
enum class Appointment(val label: String) {
    NONE("Kein Dienstamt"),
    MINISTERIAL_SERVANT("Dienstamtgehilfe"),
    ELDER("Ältester"),
    ;

    companion object {
        /** Unbekannte Werte werden bewusst auf [NONE] abgebildet. */
        fun fromValue(value: String?): Appointment = entries.firstOrNull { it.name == value } ?: NONE
    }
}

/** Fachliche Fehler beim Pflegen der Mitgliedsangaben; die Nachrichten werden direkt in der UI angezeigt. */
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
