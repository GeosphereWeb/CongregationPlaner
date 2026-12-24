package de.geosphere.congregationplaner.release.domain.repository

import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import kotlinx.coroutines.flow.Flow

/** The minimum version all apps share; readable without signing in, writable for global admins only. */
interface ReleaseRequirementRepository {
    /**
     * Emits null only when the server confirms that nothing usable is set; while offline nothing is emitted instead,
     * so that a remembered requirement stays in force.
     */
    fun observe(): Flow<ReleaseRequirement?>

    suspend fun save(requirement: ReleaseRequirement): Result<Unit>
}

/** The last known requirement on this device; it counts until the server answers. */
interface ReleaseRequirementCache {
    fun get(): ReleaseRequirement?

    fun save(requirement: ReleaseRequirement?)
}
