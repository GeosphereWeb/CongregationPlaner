package de.geosphere.congregationplaner.release.data

import de.geosphere.congregationplaner.organization.data.KeyValueStorage
import de.geosphere.congregationplaner.organization.data.createKeyValueStorage
import de.geosphere.congregationplaner.release.domain.repository.LastSeenVersionRepository

fun createLastSeenVersionRepository(): LastSeenVersionRepository =
    KeyValueLastSeenVersionRepository(createKeyValueStorage())

internal class KeyValueLastSeenVersionRepository(private val storage: KeyValueStorage) : LastSeenVersionRepository {
    override fun get(): String? = storage.getString(KEY)

    override fun save(version: String) = storage.putString(KEY, version)

    private companion object {
        const val KEY = "last_seen_version"
    }
}
