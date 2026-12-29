package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.SlotPerson
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteVisitingSpeakerUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.MoveSlotsToMemberUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException

/**
 * Taking over and linking write members (congregation admin) and slots (talk planner); so both roles are needed.
 */
@Inject
class MemberTransferPolicy(
    private val userPolicy: UserPermissionPolicy,
    private val talkPolicy: TalkSchedulePermissionPolicy,
) {
    fun canTransfer(user: AppUser): Boolean =
        userPolicy.canCreateMemberWithoutAccount(user) && talkPolicy.canPlanTalks(user)
}

/** The persons without account that an account can be linked with, sorted by name. */
@Inject
class FindLinkCandidatesUseCase {
    operator fun invoke(members: List<AppUser>): List<AppUser> =
        members.filter { !it.hasAccount }.sortedBy { it.label.lowercase() }
}

/** Result of the takeover: the new members and, per speaker not taken over, the reason. */
data class AdoptionFailure(val speaker: String, val cause: Throwable)

data class SpeakerAdoption(val adopted: List<AppUser>, val failures: List<AdoptionFailure>)

/**
 * Takes speakers from the speaker directory into the own congregation as persons without account: brother, baptized,
 * speaker, with the phone numbers and e-mail address as far as they are valid. Afterwards their slots point to the new
 * member, and the entry in the directory is removed. The order loses nothing on an error: the speaker stays in the
 * directory until their slots are switched over.
 */
@Inject
class AdoptVisitingSpeakersUseCase(
    private val createMember: CreateMemberWithoutAccountUseCase,
    private val moveSlots: MoveSlotsToMemberUseCase,
    private val deleteSpeaker: DeleteVisitingSpeakerUseCase,
    private val policy: MemberTransferPolicy,
) {
    suspend operator fun invoke(user: AppUser, speakers: List<VisitingSpeaker>): Result<SpeakerAdoption> {
        if (!policy.canTransfer(user)) return Result.failure(MemberProfileException.NotAllowed())
        val adopted = mutableListOf<AppUser>()
        val failures = mutableListOf<AdoptionFailure>()
        speakers.forEach { speaker ->
            adopt(user, speaker).fold(
                onSuccess = { adopted += it },
                onFailure = { failures += AdoptionFailure(speaker.label(), it) },
            )
        }
        return Result.success(SpeakerAdoption(adopted, failures))
    }

    private suspend fun adopt(user: AppUser, speaker: VisitingSpeaker): Result<AppUser> =
        createMember(user, speaker.toMemberProfile()).mapCatching { member ->
            moveSlots(user, SlotPerson.External(speaker.id), member.toMemberRef()).getOrThrow()
            deleteSpeaker(user, speaker.id).getOrThrow()
            member
        }
}

/** Gives the absences of the person [fromId] to the account [toId]; a repeated run adds nothing twice. */
@Inject
class MoveAbsencesUseCase(private val absences: AbsenceRepository) {
    suspend operator fun invoke(user: AppUser, fromId: String, toId: String): Result<Unit> = runCatching {
        val congregation = user.congregation ?: throw MemberProfileException.NotAllowed()
        val existing = absences.loadOf(congregation, toId).map { it.from to it.to }.toSet()
        absences.loadOf(congregation, fromId).forEach { absence ->
            if (absence.from to absence.to !in existing) {
                absences.add(congregation, absence.copy(id = "", memberId = toId)).getOrThrow()
            }
        }
    }.onFailure { if (it is CancellationException) throw it }
}

/**
 * Links [account] (a member with account) with [person] (without account): the data of the person moves to the account,
 * their slots then point to the account, and the person without account is removed. On an error the person remains so
 * that the operation can be repeated.
 */
@Inject
class LinkMemberAccountUseCase(
    private val updateProfile: UpdateMemberProfileUseCase,
    private val moveSlots: MoveSlotsToMemberUseCase,
    private val removeMember: RemoveMemberUseCase,
    private val moveAbsences: MoveAbsencesUseCase,
    private val policy: MemberTransferPolicy,
) {
    suspend operator fun invoke(user: AppUser, account: AppUser, person: AppUser): Result<AppUser> = when {
        !policy.canTransfer(user) -> Result.failure(MemberProfileException.NotAllowed())
        !account.hasAccount || person.hasAccount || account.uid == person.uid ->
            Result.failure(IllegalArgumentException("Bitte ein Mitglied mit Konto und eine Person ohne Konto wählen."))
        else -> updateProfile(user, account.copy(profile = person.profile), person.uid).mapCatching { linked ->
            moveSlots(user, SlotPerson.Member(person.uid), linked.toMemberRef()).getOrThrow()
            // Before the removal, which deletes the absences of the person.
            moveAbsences(user, person.uid, linked.uid).getOrThrow()
            // The family of the person moves to the account like the rest of the profile.
            removeMember(user, person, newFamilyHead = linked.uid).getOrThrow()
            linked
        }
    }
}

private fun AppUser.toMemberRef() = MemberRef(uid, profile.lastName, profile.firstName)

private fun VisitingSpeaker.label(): String = listOf(lastName, firstName).filter(String::isNotBlank).joinToString(", ")

/**
 * A taken-over speaker keeps their talks. Speakers need an appointment, but the speaker directory knows none: they are
 * created as elder, the admin corrects it if needed. Invalid phone numbers and addresses stay empty.
 */
internal fun VisitingSpeaker.toMemberProfile(): MemberProfile = MemberProfile(
    lastName = lastName,
    firstName = firstName,
    gender = Gender.MALE,
    baptized = true,
    appointment = Appointment.ELDER,
    isSpeaker = true,
    mobilePhone = mobilePhone.takeIf(MemberProfile::isValidPhone).orEmpty(),
    landlinePhone = landlinePhone.takeIf(MemberProfile::isValidPhone).orEmpty(),
    emails = listOf(email).filter { it.isNotBlank() && MemberProfile.isValidEmail(it) },
    talkNumbers = talkNumbers,
)
