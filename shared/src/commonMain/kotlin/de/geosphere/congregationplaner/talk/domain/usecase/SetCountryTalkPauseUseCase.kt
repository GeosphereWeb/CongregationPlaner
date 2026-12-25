package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * Sets or removes (`null`) the pause of a talk for the whole country; only global administrators may do this.
 * Number 1 to [Talk.MAX_NUMBER], the end must not be before the start; the title versions stay untouched.
 */
@Inject
class SetCountryTalkPauseUseCase(
    private val repository: TalkCatalogRepository,
    private val policy: TalkReferenceDataPolicy,
) {
    suspend operator fun invoke(user: AppUser, country: CountryRef, number: Int, pause: TalkPause?): Result<Unit> =
        when {
            !policy.canManage(user) -> Result.failure(TalkReferenceException.NotAllowed())
            number !in 1..Talk.MAX_NUMBER || pause?.isValid == false ->
                Result.failure(TalkReferenceException.InvalidTalk())
            else -> repository.setPause(country, number, pause)
        }
}
