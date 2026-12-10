package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import de.geosphere.congregationplaner.talk.domain.model.sortedByStart
import de.geosphere.congregationplaner.talk.domain.model.validateTalkVersions
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * Legt einen Vortrag der Liste eines Landes an oder ändert ihn; Nummer 1 bis [Talk.MAX_NUMBER], Titel zugeschnitten,
 * Varianten nach Beginn sortiert und mit [validateTalkVersions] geprüft.
 */
@Inject
class SaveTalkUseCase(private val repository: TalkCatalogRepository, private val policy: TalkReferenceDataPolicy) {
    suspend operator fun invoke(user: AppUser, country: CountryRef, talk: Talk): Result<Talk> {
        if (!policy.canManage(user)) return Result.failure(TalkReferenceException.NotAllowed())
        val cleaned = talk.copy(versions = talk.versions.map { it.copy(title = it.title.trim()) }.sortedByStart())
        if (cleaned.number !in 1..Talk.MAX_NUMBER || validateTalkVersions(cleaned.versions) != null) {
            return Result.failure(TalkReferenceException.InvalidTalk())
        }
        return repository.save(country, cleaned)
    }
}
