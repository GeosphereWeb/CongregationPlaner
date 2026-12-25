package de.geosphere.congregationplaner.event.domain.repository

import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import kotlinx.coroutines.flow.Flow

/** Access to the special events of a congregation (`…/congregation/{id}/events/{id}`). */
interface SpecialEventRepository {
    /** All events; only the congregation admin may read them. */
    fun observeAll(congregation: CongregationRef): Flow<List<SpecialEvent>>

    /**
     * The events addressed to one of the [groups]. Members may only query this way, and only with their own groups
     * (ADR-0033).
     */
    fun observeFor(congregation: CongregationRef, groups: Set<EventAudience>): Flow<List<SpecialEvent>>

    /** Creates the event if [SpecialEvent.id] is empty, otherwise overwrites it; returns it with its ID. */
    suspend fun save(congregation: CongregationRef, event: SpecialEvent): Result<SpecialEvent>

    suspend fun delete(congregation: CongregationRef, id: String): Result<Unit>
}
