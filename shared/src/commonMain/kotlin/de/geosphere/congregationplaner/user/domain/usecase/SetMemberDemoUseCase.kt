package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject

/** The congregation admin [user] switches demo mode of [member]; never their own, only for members with an account. */
@Inject
class SetMemberDemoUseCase(private val repository: UserRepository, private val policy: UserPermissionPolicy) {
    suspend operator fun invoke(user: AppUser, member: AppUser, demo: Boolean): Result<AppUser> {
        val congregation = user.congregation?.takeIf { policy.canEditMember(user, member) }
        return when {
            member.uid.isBlank() -> Result.failure(IllegalArgumentException("Das Mitglied hat keine ID."))
            congregation == null -> Result.failure(MemberProfileException.NotAllowed())
            demo && !member.hasAccount -> Result.failure(MemberProfileException.AccessWithoutAccount())
            else -> repository.updateMember(congregation, member.copy(isDemo = demo))
        }
    }
}
