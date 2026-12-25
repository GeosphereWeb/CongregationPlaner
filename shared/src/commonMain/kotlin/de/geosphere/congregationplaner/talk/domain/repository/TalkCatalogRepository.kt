package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.coroutines.flow.Flow

interface TalkCatalogRepository {
    /** The talk list of the country. */
    fun observeTalks(country: CountryRef): Flow<List<Talk>>

    /** Creates or overwrites the talk; the number is the document ID. */
    suspend fun save(country: CountryRef, talk: Talk): Result<Talk>

    suspend fun delete(country: CountryRef, number: Int): Result<Unit>

    /** Sets the pause of the country for the talk or removes it (`null`); the versions stay untouched. */
    suspend fun setPause(country: CountryRef, number: Int, pause: TalkPause?): Result<Unit>
}
