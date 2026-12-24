package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

expect fun createServiceGroupRepository(): ServiceGroupRepository

internal const val SERVICE_GROUPS_SUBCOLLECTION = "serviceGroups"

/** The field of the member document that names the service group; leaders and assistants query by it. */
internal const val SERVICE_GROUP_ID_FIELD = "serviceGroupId"

internal val CongregationRef.serviceGroupsPath: String get() = "$documentPath/$SERVICE_GROUPS_SUBCOLLECTION"

fun unavailableServiceGroupRepository(platform: String): ServiceGroupRepository = object : ServiceGroupRepository {
    private fun <T> unavailable(): Result<T> =
        Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

    override fun observeServiceGroups(congregation: CongregationRef): Flow<List<ServiceGroup>> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override fun observeServiceGroup(congregation: CongregationRef, id: String): Flow<ServiceGroup?> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override suspend fun save(congregation: CongregationRef, group: ServiceGroup): Result<ServiceGroup> = unavailable()

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> = unavailable()
}
