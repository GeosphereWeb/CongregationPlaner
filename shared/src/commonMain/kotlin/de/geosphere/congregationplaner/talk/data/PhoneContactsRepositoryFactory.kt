package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.PhoneContact
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.repository.PhoneContactsRepository

/** Platform choice of the phone book, like the repository factories; only Android has one. */
expect fun createPhoneContactsRepository(): PhoneContactsRepository

internal object UnavailablePhoneContactsRepository : PhoneContactsRepository {
    override val isAvailable: Boolean = false

    override suspend fun save(contact: PhoneContact): Result<PhoneContactSaved> =
        Result.failure(UnsupportedOperationException("Kontakte gibt es nur in der Android-App."))
}
