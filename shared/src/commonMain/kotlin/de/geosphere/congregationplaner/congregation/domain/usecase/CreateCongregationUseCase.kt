package de.geosphere.congregationplaner.congregation.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationException
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.permission.CongregationPermissionPolicy
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * The global admin [user] creates a congregation in the circuit [circuitIds] without becoming its member (ADR-0013).
 * The name must still be free in the circuit.
 */
@Inject
class CreateCongregationUseCase(
    private val repository: CongregationMetadataRepository,
    private val policy: CongregationPermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, circuitIds: List<String>, name: String): Result<CongregationMetadata> {
        if (!policy.canCreate(user)) return Result.failure(CongregationException.NotAllowed())
        return repository.createWithFreeName(circuitIds, name, createdBy = user.uid, firstAdmin = null)
    }
}
