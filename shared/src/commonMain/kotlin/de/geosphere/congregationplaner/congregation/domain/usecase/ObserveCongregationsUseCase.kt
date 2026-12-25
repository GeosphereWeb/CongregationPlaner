package de.geosphere.congregationplaner.congregation.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

/** The congregations of the circuit [circuitIds] (IDs from the region down to the circuit). */
@Inject
class ObserveCongregationsUseCase(private val repository: CongregationMetadataRepository) {
    operator fun invoke(circuitIds: List<String>): Flow<List<CongregationMetadata>> = repository.observeAll(circuitIds)
}
