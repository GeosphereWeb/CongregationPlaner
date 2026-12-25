package de.geosphere.congregationplaner.congregation.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationException
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.model.CongregationName
import de.geosphere.congregationplaner.congregation.domain.permission.CongregationPermissionPolicy
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * [user] saves changes of an existing congregation; a new name must still be free in the circuit and the period of
 * the home page valid.
 */
@Inject
class SaveCongregationUseCase(
    private val repository: CongregationMetadataRepository,
    private val policy: CongregationPermissionPolicy,
) {
    suspend operator fun invoke(
        user: AppUser,
        circuitIds: List<String>,
        congregation: CongregationMetadata,
    ): Result<CongregationMetadata> {
        require(congregation.id.isNotBlank()) { "A new congregation is created with CreateCongregationUseCase." }
        val error = when {
            !policy.canEdit(user, congregation) -> CongregationException.NotAllowed()
            !congregation.eventHorizon.isValid -> CongregationException.InvalidEventHorizon()
            else -> CongregationName.validate(congregation.name)
        }
        if (error != null) return Result.failure(error)
        val trimmed = congregation.copy(name = congregation.name.trim())
        return repository.findNameOwner(circuitIds, trimmed.name).fold(
            onSuccess = { owner ->
                if (owner != null && owner != trimmed.id) {
                    Result.failure(CongregationException.NameTaken())
                } else {
                    repository.save(circuitIds, trimmed)
                }
            },
            onFailure = { Result.failure(it) },
        )
    }
}
