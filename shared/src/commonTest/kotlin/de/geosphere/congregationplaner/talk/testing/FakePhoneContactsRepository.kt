package de.geosphere.congregationplaner.talk.testing

import de.geosphere.congregationplaner.talk.domain.model.PhoneContact
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.repository.PhoneContactsRepository
import kotlinx.coroutines.CompletableDeferred

/** In-Memory-[PhoneContactsRepository]; [gate] hält `save` an, bis er erfüllt ist. */
internal class FakePhoneContactsRepository(override val isAvailable: Boolean = true) : PhoneContactsRepository {
    val saved = mutableListOf<PhoneContact>()
    var result: Result<PhoneContactSaved> = Result.success(PhoneContactSaved.CREATED)
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun save(contact: PhoneContact): Result<PhoneContactSaved> {
        gate?.await()
        saved += contact
        return result
    }
}
