package de.geosphere.congregationplaner.congregation.data

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.model.NewCongregationAdmin
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

expect fun createCongregationMetadataRepository(): CongregationMetadataRepository

/** Firestore field of the period of the home page (ADR-0037). */
internal const val EVENT_HORIZON_FIELD = "event_horizon"
internal const val HALL_ADDRESS_FIELD = "hall_address"

/** The name documents of the congregations below the circuit [circuitIds] (see `CongregationName`). */
internal fun uniqueCongregationNamesCollectionPath(circuitIds: List<String>): String =
    "${OrgLevel.CIRCUIT.collectionPath(circuitIds.dropLast(1))}/${circuitIds.last()}/uniqueCongregationNames"

/**
 * The tombstones of deleted congregations below the circuit [circuitIds] (ADR-0047): one empty document per deleted
 * congregation ID, so that nobody recreates the ID and takes over the remaining members.
 */
internal fun deletedCongregationsCollectionPath(circuitIds: List<String>): String =
    "${OrgLevel.CIRCUIT.collectionPath(circuitIds.dropLast(1))}/${circuitIds.last()}/deletedCongregations"

/** The member document of the first admin: approved, role congregation admin, names from the auth profile. */
internal fun NewCongregationAdmin.toMember(): AppUser = AppUser(
    uid = uid,
    email = email,
    displayName = displayName,
    roles = setOf(CongregationRole.CONGREGATION_ADMIN),
    approved = true,
    profile = MemberProfile(firstName = firstName, lastName = lastName),
)

/** The congregation collection below the circuit [circuitIds]. */
internal fun congregationCollectionPath(circuitIds: List<String>): String =
    OrgLevel.CONGREGATION.collectionPath(circuitIds)

fun unavailableCongregationMetadataRepository(platform: String): CongregationMetadataRepository =
    object : CongregationMetadataRepository {
        override fun observeAll(circuitIds: List<String>): Flow<List<CongregationMetadata>> = flow {
            throw UnsupportedOperationException("Firestore is not configured for $platform.")
        }

        override suspend fun findNameOwner(circuitIds: List<String>, name: String): Result<String?> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

        override suspend fun create(
            circuitIds: List<String>,
            congregation: CongregationMetadata,
            createdBy: String,
            firstAdmin: NewCongregationAdmin?,
        ): Result<CongregationMetadata> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

        override suspend fun save(
            circuitIds: List<String>,
            congregation: CongregationMetadata,
        ): Result<CongregationMetadata> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

        override suspend fun delete(circuitIds: List<String>, congregationId: String): Result<Unit> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))
    }
