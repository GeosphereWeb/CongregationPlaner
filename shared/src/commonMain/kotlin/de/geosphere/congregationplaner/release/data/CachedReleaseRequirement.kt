package de.geosphere.congregationplaner.release.data

import de.geosphere.congregationplaner.organization.data.KeyValueStorage
import de.geosphere.congregationplaner.organization.data.createKeyValueStorage
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementCache

fun createReleaseRequirementCache(): ReleaseRequirementCache = CachedReleaseRequirement(createKeyValueStorage())

internal class CachedReleaseRequirement(private val storage: KeyValueStorage) : ReleaseRequirementCache {
    override fun get(): ReleaseRequirement? =
        releaseRequirement(storage.getString(KEY_MIN_VERSION), storage.getString(KEY_DOWNLOAD_URL))

    override fun save(requirement: ReleaseRequirement?) {
        if (requirement == null) {
            storage.remove(KEY_MIN_VERSION)
            storage.remove(KEY_DOWNLOAD_URL)
        } else {
            storage.putString(KEY_MIN_VERSION, requirement.minVersion)
            storage.putString(KEY_DOWNLOAD_URL, requirement.downloadUrl)
        }
    }

    private companion object {
        const val KEY_MIN_VERSION = "required_min_version"
        const val KEY_DOWNLOAD_URL = "required_download_url"
    }
}
