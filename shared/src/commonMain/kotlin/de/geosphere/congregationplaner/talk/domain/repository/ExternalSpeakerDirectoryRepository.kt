package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import kotlinx.coroutines.flow.Flow

/**
 * The directory of external speakers (circuit → congregation → speaker) below the own congregation. The `save` methods
 * create the entry if the ID is empty, otherwise overwrite it; they return it with its ID.
 */
interface ExternalSpeakerDirectoryRepository {
    fun observeCircuits(congregation: CongregationRef): Flow<List<ExternalCircuit>>

    fun observeCongregations(congregation: CongregationRef): Flow<List<ExternalCongregation>>

    fun observeSpeakers(congregation: CongregationRef): Flow<List<VisitingSpeaker>>

    suspend fun saveCircuit(congregation: CongregationRef, circuit: ExternalCircuit): Result<ExternalCircuit>

    suspend fun saveCongregation(
        congregation: CongregationRef,
        externalCongregation: ExternalCongregation,
    ): Result<ExternalCongregation>

    suspend fun saveSpeaker(congregation: CongregationRef, speaker: VisitingSpeaker): Result<VisitingSpeaker>

    suspend fun deleteCircuit(congregation: CongregationRef, id: String): Result<Unit>

    suspend fun deleteCongregation(congregation: CongregationRef, id: String): Result<Unit>

    suspend fun deleteSpeaker(congregation: CongregationRef, id: String): Result<Unit>
}
