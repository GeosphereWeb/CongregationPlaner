package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The talk list by number; inactive talks are included too, the selection filters them. */
@Inject
class ObserveTalkCatalogUseCase(private val repository: TalkCatalogRepository) {
    operator fun invoke(country: CountryRef): Flow<List<Talk>> =
        repository.observeTalks(country).map { talks -> talks.sortedBy { it.number } }

    /** The list of the country of the own congregation; empty without a congregation. */
    operator fun invoke(user: AppUser): Flow<List<Talk>> =
        user.congregation?.let { invoke(it.country) } ?: flowOf(emptyList())
}
