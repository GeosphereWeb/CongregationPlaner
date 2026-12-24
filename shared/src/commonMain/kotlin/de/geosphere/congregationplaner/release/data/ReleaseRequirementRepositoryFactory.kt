package de.geosphere.congregationplaner.release.data

import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

expect fun createReleaseRequirementRepository(): ReleaseRequirementRepository

internal const val APP_CONFIG_COLLECTION = "appConfig"
internal const val RELEASE_DOCUMENT = "release"
internal const val MIN_VERSION_FIELD = "minVersion"
internal const val DOWNLOAD_URL_FIELD = "downloadUrl"

/** Null when a field is missing; such a document must not block anyone. */
internal fun releaseRequirement(minVersion: String?, downloadUrl: String?): ReleaseRequirement? =
    if (minVersion == null || downloadUrl == null) null else ReleaseRequirement(minVersion, downloadUrl)

fun unavailableReleaseRequirementRepository(platform: String): ReleaseRequirementRepository =
    object : ReleaseRequirementRepository {
        private fun unavailable() = UnsupportedOperationException("Firestore is not configured for $platform.")

        override fun observe(): Flow<ReleaseRequirement?> = flow { throw unavailable() }

        override suspend fun save(requirement: ReleaseRequirement): Result<Unit> = Result.failure(unavailable())
    }
