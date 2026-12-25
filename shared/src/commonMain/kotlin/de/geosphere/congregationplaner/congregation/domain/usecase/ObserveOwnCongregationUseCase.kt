package de.geosphere.congregationplaner.congregation.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The congregation of the user (name, hall address …); `null` without a congregation or while it is missing. */
@Inject
class ObserveOwnCongregationUseCase(private val repository: CongregationMetadataRepository) {
    operator fun invoke(user: AppUser): Flow<CongregationMetadata?> {
        val congregation = user.congregation ?: return flowOf(null)
        return repository.observeAll(congregation.circuitIds).map { all ->
            all.firstOrNull { it.id == congregation.congregationId }
        }
    }
}
