package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import kotlinx.coroutines.flow.Flow

interface WeekEventRepository {
    /** The week events of the country. */
    fun observeWeekEvents(country: CountryRef): Flow<List<WeekEvent>>

    /** Creates the event if [WeekEvent.id] is empty, otherwise overwrites it; returns it with its ID. */
    suspend fun save(country: CountryRef, event: WeekEvent): Result<WeekEvent>

    suspend fun delete(country: CountryRef, id: String): Result<Unit>
}
