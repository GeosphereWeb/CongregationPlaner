package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.familyOf
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * The congregation admin [user] removes [member] from the congregation. If [member] was a family head, their family
 * gets [newFamilyHead] as head (when linking with an account); without a new head it dissolves. The family is switched
 * before removal so that no member points to a removed head.
 */
@Inject
class RemoveMemberUseCase(
    private val repository: UserRepository,
    private val absences: AbsenceRepository,
    private val policy: UserPermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, member: AppUser, newFamilyHead: String? = null): Result<Unit> {
        if (member.uid.isBlank()) return Result.failure(IllegalArgumentException("Das Mitglied hat keine ID."))
        val congregation = user.congregation
        if (congregation == null || !policy.canEditMember(user, member)) {
            return Result.failure(MemberProfileException.NotAllowed())
        }
        return runCatching {
            familyOf(repository.observeMembers(congregation).first(), member.uid).forEach { relative ->
                val profile = relative.profile.copy(familyHeadId = newFamilyHead).normalized()
                repository.updateMemberProfile(congregation, relative.copy(profile = profile)).getOrThrow()
            }
            // Read before the removal, so that an error here leaves everything as it was.
            absences.loadOf(congregation, member.uid)
        }.mapCatching { own ->
            repository.removeMember(congregation, member.uid).getOrThrow()
            // Only now, so that a failed removal keeps them. A leftover entry is never shown: the member is gone.
            own.forEach { absences.delete(congregation, it.id) }
        }.onFailure { if (it is CancellationException) throw it }
    }
}
