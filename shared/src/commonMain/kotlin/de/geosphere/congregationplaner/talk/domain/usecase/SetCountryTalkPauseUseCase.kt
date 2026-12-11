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
 * Setzt oder entfernt (`null`) die Pause eines Vortrags für das ganze Land; nur globale Administratoren dürfen das.
 * Nummer 1 bis [Talk.MAX_NUMBER], das Ende darf nicht vor dem Beginn liegen; die Titelvarianten bleiben unberührt.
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
