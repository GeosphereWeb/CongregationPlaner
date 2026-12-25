package de.geosphere.congregationplaner.congregation.domain.repository

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.model.NewCongregationAdmin
import kotlinx.coroutines.flow.Flow

/**
 * The congregations of a circuit. [circuitIds] are the IDs from the region down to the circuit (see
 * `CongregationRef.circuitIds` and `OrgLevel.collectionPath`).
 */
interface CongregationMetadataRepository {
    fun observeAll(circuitIds: List<String>): Flow<List<CongregationMetadata>>

    /** The ID of the congregation that carries the name in the circuit, or `null` if it is free. */
    suspend fun findNameOwner(circuitIds: List<String>, name: String): Result<String?>

    /**
     * Creates the congregation with its name document; with [firstAdmin] also their member document in the same atomic
     * write (approved, role congregation admin). [congregation] has no ID yet.
     */
    suspend fun create(
        circuitIds: List<String>,
        congregation: CongregationMetadata,
        createdBy: String,
        firstAdmin: NewCongregationAdmin?,
    ): Result<CongregationMetadata>

    /** Saves an existing congregation; with a new name the name document moves along. */
    suspend fun save(circuitIds: List<String>, congregation: CongregationMetadata): Result<CongregationMetadata>

    /**
     * Deletes the congregation together with its name document and writes a tombstone so that the ID cannot be created
     * again (ADR-0047).
     */
    suspend fun delete(circuitIds: List<String>, congregationId: String): Result<Unit>
}
