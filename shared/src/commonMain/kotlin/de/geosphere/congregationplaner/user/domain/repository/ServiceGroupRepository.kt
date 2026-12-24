package de.geosphere.congregationplaner.user.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import kotlinx.coroutines.flow.Flow

/** Access to the service groups of a congregation (`…/congregation/{id}/serviceGroups/{id}`, ADR-0055). */
interface ServiceGroupRepository {
    /** All groups; the rules allow this only to congregation admins. */
    fun observeServiceGroups(congregation: CongregationRef): Flow<List<ServiceGroup>>

    /** A single group, which its leader and assistants may read too; `null` while it does not exist. */
    fun observeServiceGroup(congregation: CongregationRef, id: String): Flow<ServiceGroup?>

    /** Creates the group if [ServiceGroup.id] is empty, otherwise overwrites it; returns it with its id. */
    suspend fun save(congregation: CongregationRef, group: ServiceGroup): Result<ServiceGroup>

    suspend fun delete(congregation: CongregationRef, id: String): Result<Unit>
}
