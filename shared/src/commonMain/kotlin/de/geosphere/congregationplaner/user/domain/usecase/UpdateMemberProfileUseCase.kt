package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.formatPhoneNumber
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject

/**
 * The congregation admin [user] saves all personal data of [member]. If a family head changes the service group, their
 * family moves along (ADR-0055). `replacedUid` is, when linking, the person without account whose data [member] takes
 * over.
 */
@Inject
class UpdateMemberProfileUseCase(private val repository: UserRepository, private val policy: UserPermissionPolicy) {
    suspend operator fun invoke(user: AppUser, member: AppUser, replacedUid: String? = null): Result<AppUser> {
        if (member.uid.isBlank()) return Result.failure(IllegalArgumentException("Das Mitglied hat keine ID."))
        val congregation = user.congregation
        if (congregation == null || !policy.canEditProfile(user, member)) {
            return Result.failure(MemberProfileException.NotAllowed())
        }
        // For persons without account the name is the only way to recognise them.
        return member.profile.validated(requireName = !member.hasAccount)
            .mapCatching { profile ->
                val assignments = repository
                    .checkedAssignments(congregation, member.uid, profile, replacedUid)
                    .getOrThrow()
                // The head comes last: a repeated attempt recognizes the old group only by the stored head.
                (assignments.relatives + member.copy(profile = assignments.profile))
                    .map { repository.updateMemberProfile(congregation, it).getOrThrow() }
                    .last()
            }
    }
}

/**
 * Trims the inputs, formats the phone numbers, omits empty e-mail fields and empty emergency contacts and checks
 * everything against the same limits as the Firestore security rules (the numbers of the emergency contacts are checked
 * only by the app).
 */
internal fun MemberProfile.validated(requireName: Boolean): Result<MemberProfile> {
    val cleaned = cleaned()
    val error = when {
        requireName && (cleaned.lastName.isEmpty() || cleaned.firstName.isEmpty()) ->
            MemberProfileException.MissingName()
        maxOf(cleaned.lastName.length, cleaned.firstName.length) > MemberProfile.MAX_NAME_LENGTH ->
            MemberProfileException.NameTooLong()
        cleaned.appointment != Appointment.NONE && !cleaned.canHaveAppointment ->
            MemberProfileException.AppointmentNotAllowed()
        cleaned.isSpeaker && !cleaned.canBeSpeaker -> MemberProfileException.SpeakerNotAllowed()
        !cleaned.hasValidTalks() -> MemberProfileException.InvalidTalks()
        !MemberProfile.isValidPhone(cleaned.mobilePhone) || !MemberProfile.isValidPhone(cleaned.landlinePhone) ->
            MemberProfileException.InvalidPhone()
        cleaned.emails.size > MemberProfile.MAX_EMAILS -> MemberProfileException.TooManyEmails()
        !cleaned.emails.all(MemberProfile::isValidEmail) -> MemberProfileException.InvalidEmail()
        else -> cleaned.addressError()
    }
    return error?.let { Result.failure(it) } ?: Result.success(cleaned)
}

private fun MemberProfile.hasValidTalks(): Boolean = (isSpeaker || talkNumbers.isEmpty()) &&
    talkNumbers.size <= MemberProfile.MAX_TALKS &&
    talkNumbers.all { it in 1..MemberProfile.MAX_TALK_NUMBER }

private fun MemberProfile.cleaned(): MemberProfile = copy(
    talkNumbers = talkNumbers.distinct().sorted(),
    lastName = lastName.trim(),
    firstName = firstName.trim(),
    mobilePhone = formatPhoneNumber(mobilePhone),
    landlinePhone = formatPhoneNumber(landlinePhone),
    emails = emails.map(String::trim).filter(String::isNotEmpty),
    street = street.trim(),
    postalCode = postalCode.trim(),
    city = city.trim(),
    emergencyContacts = emergencyContacts
        .map { contact ->
            val phones = contact.phones.map(::formatPhoneNumber).filter(String::isNotEmpty)
            val formatted = contact.copy(
                name = contact.name.trim(),
                relation = contact.relation.trim(),
                phones = phones,
            )
            formatted.copy(city = contact.city.trim().ifEmpty { formatted.areaName.orEmpty() })
        }
        .filterNot { it.name.isEmpty() && it.relation.isEmpty() && it.phones.isEmpty() },
)

private fun MemberProfile.addressError(): MemberProfileException? = when {
    street.length > MemberProfile.MAX_STREET_LENGTH ||
        postalCode.length > MemberProfile.MAX_POSTAL_CODE_LENGTH ||
        city.length > MemberProfile.MAX_CITY_LENGTH -> MemberProfileException.AddressTooLong()
    emergencyContacts.size > MemberProfile.MAX_EMERGENCY_CONTACTS -> MemberProfileException.TooManyContacts()
    emergencyContacts.any { it.name.isEmpty() || it.phones.isEmpty() } -> MemberProfileException.IncompleteContact()
    emergencyContacts.any { it.phones.size > MemberProfile.MAX_PHONES_PER_CONTACT } ->
        MemberProfileException.TooManyPhones()
    emergencyContacts.any { !it.isValid() } -> MemberProfileException.InvalidContact()
    else -> null
}

private fun EmergencyContact.isValid(): Boolean = name.length <= MemberProfile.MAX_CONTACT_NAME_LENGTH &&
    relation.length <= MemberProfile.MAX_RELATION_LENGTH &&
    city.length <= MemberProfile.MAX_CITY_LENGTH &&
    phones.all(MemberProfile::isValidPhone)
