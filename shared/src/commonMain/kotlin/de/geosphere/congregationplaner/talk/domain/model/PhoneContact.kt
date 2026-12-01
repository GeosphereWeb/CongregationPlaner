package de.geosphere.congregationplaner.talk.domain.model

/**
 * A speaker as a contact in the phone book. [speakerId] is stored invisibly in the contact so that saving the same
 * speaker again updates it; `null` fields are not written.
 */
data class PhoneContact(
    val speakerId: String,
    val firstName: String,
    val lastName: String,
    val mobilePhone: String?,
    val landlinePhone: String?,
    val email: String?,
    val organization: String?,
)

enum class PhoneContactSaved { CREATED, UPDATED }

/** The contact group the speakers are put into. */
const val PHONE_CONTACT_GROUP = "Vortragsredner"

/** The user did not grant the contacts permission. */
class PhoneContactsPermissionDenied : Exception("Contacts permission denied")

/** The saved speaker as a contact; [congregationName] becomes the company. Blank values are left out. */
internal fun VisitingSpeaker.toPhoneContact(congregationName: String?): PhoneContact = PhoneContact(
    speakerId = id,
    firstName = firstName.trim(),
    lastName = lastName.trim(),
    mobilePhone = mobilePhone.trim().ifEmpty { null },
    landlinePhone = landlinePhone.trim().ifEmpty { null },
    email = email.trim().ifEmpty { null },
    organization = congregationName?.trim()?.ifEmpty { null },
)
