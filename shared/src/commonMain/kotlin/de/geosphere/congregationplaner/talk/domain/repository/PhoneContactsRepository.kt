package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.talk.domain.model.PhoneContact
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved

/** The phone book of the device; only the Android app has one ([isAvailable]). */
interface PhoneContactsRepository {
    val isAvailable: Boolean

    /** Creates the contact or updates the one saved earlier for the same speaker. */
    suspend fun save(contact: PhoneContact): Result<PhoneContactSaved>
}
