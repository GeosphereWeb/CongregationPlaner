package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject

/**
 * Saves the own contact data of the signed-in member (names, phone, e-mail, address, emergency contacts) from [form]
 * in the own member document. Both names are mandatory; category, baptism, appointment and speaker stay as the admin
 * set
 * them. A global admin without member document saves names, phone and e-mail addresses in their admin document instead.
 */
@Inject
class UpdateOwnProfileUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(user: AppUser, form: MemberProfile): Result<AppUser> {
        if (user.isGlobalAdmin && !user.isMember) return saveGlobalAdminProfile(user, form)
        val congregation = user.congregation
            ?: return Result.failure(IllegalStateException("Ohne Versammlung gibt es kein Mitgliedsdokument."))
        if (!user.isMember) {
            return Result.failure(IllegalStateException("Als globaler Admin hast du kein Mitgliedsdokument."))
        }
        return user.profile.withOwnFieldsOf(form).validated(requireName = true).fold(
            onSuccess = { repository.updateOwnProfile(congregation, user.copy(profile = it)) },
            onFailure = { Result.failure(it) },
        )
    }

    private suspend fun saveGlobalAdminProfile(user: AppUser, form: MemberProfile): Result<AppUser> =
        user.profile.withOwnFieldsOf(form).validated(requireName = true).fold(
            onSuccess = { profile ->
                repository.updateGlobalAdminProfile(user.uid, profile).map { user.copy(profile = profile) }
            },
            onFailure = { Result.failure(it) },
        )
}
