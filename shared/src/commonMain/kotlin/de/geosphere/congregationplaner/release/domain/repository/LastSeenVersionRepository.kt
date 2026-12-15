package de.geosphere.congregationplaner.release.domain.repository

/** The release whose notes the user confirmed last ("Verstanden"), stored on this device. */
interface LastSeenVersionRepository {
    fun get(): String?

    fun save(version: String)
}
