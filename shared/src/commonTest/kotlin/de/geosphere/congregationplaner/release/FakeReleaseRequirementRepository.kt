package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Keeps the requirement in memory; [saveError] makes the next writes fail, [loadError] every read. */
internal class FakeReleaseRequirementRepository(stored: ReleaseRequirement? = null) : ReleaseRequirementRepository {
    val stored = MutableStateFlow(stored)
    var saveError: Throwable? = null
    var loadError: Throwable? = null
    var saves = 0
        private set

    override fun observe(): Flow<ReleaseRequirement?> = stored.map { value ->
        loadError?.let { throw it }
        value
    }

    override suspend fun save(requirement: ReleaseRequirement): Result<Unit> {
        saveError?.let { return Result.failure(it) }
        saves += 1
        stored.value = requirement
        return Result.success(Unit)
    }
}
