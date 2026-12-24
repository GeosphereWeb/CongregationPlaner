package de.geosphere.congregationplaner.user.testing

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** In-memory [ServiceGroupRepository]; new groups get the ids `group-1`, `group-2` … */
internal class FakeServiceGroupRepository(groups: List<ServiceGroup> = emptyList()) : ServiceGroupRepository {
    val groups = MutableStateFlow(groups)

    var saveResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)

    /** Lets the observing flows fail with this error. */
    var observeError: Throwable? = null

    var requestedCongregation: CongregationRef? = null
        private set
    val savedGroups = mutableListOf<ServiceGroup>()
    val deletedIds = mutableListOf<String>()

    override fun observeServiceGroups(congregation: CongregationRef): Flow<List<ServiceGroup>> {
        requestedCongregation = congregation
        return observeError?.let { error -> flow { throw error } } ?: groups
    }

    override fun observeServiceGroup(congregation: CongregationRef, id: String): Flow<ServiceGroup?> =
        observeServiceGroups(congregation).map { groups -> groups.firstOrNull { it.id == id } }

    override suspend fun save(congregation: CongregationRef, group: ServiceGroup): Result<ServiceGroup> =
        saveResult.map {
            val saved = if (group.id.isBlank()) group.copy(id = "group-${savedGroups.size + 1}") else group
            savedGroups += saved
            groups.value = groups.value.filterNot { it.id == saved.id } + saved
            saved
        }

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> = deleteResult.onSuccess {
        deletedIds += id
        groups.value = groups.value.filterNot { it.id == id }
    }
}
