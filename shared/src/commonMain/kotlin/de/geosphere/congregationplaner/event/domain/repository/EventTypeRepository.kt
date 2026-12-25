package de.geosphere.congregationplaner.event.domain.repository

import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import kotlinx.coroutines.flow.Flow

/** Access to the event types of a congregation (`…/congregation/{id}/eventTypes/{id}`, ADR-0036). */
interface EventTypeRepository {
    fun observeEventTypes(congregation: CongregationRef): Flow<List<EventType>>

    /** Creates the type if [EventType.id] is empty, otherwise overwrites it; returns it with its ID. */
    suspend fun save(congregation: CongregationRef, type: EventType): Result<EventType>

    suspend fun delete(congregation: CongregationRef, id: String): Result<Unit>
}
