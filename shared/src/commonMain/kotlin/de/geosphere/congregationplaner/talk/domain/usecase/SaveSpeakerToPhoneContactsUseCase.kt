package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.toPhoneContact
import de.geosphere.congregationplaner.talk.domain.repository.PhoneContactsRepository
import dev.zacsweers.metro.Inject

/** Saves an external speaker to the phone book; only a saved speaker (with id) can be recognised again later. */
@Inject
class SaveSpeakerToPhoneContactsUseCase(private val repository: PhoneContactsRepository) {
    val isAvailable: Boolean get() = repository.isAvailable

    suspend operator fun invoke(speaker: VisitingSpeaker, congregationName: String?): Result<PhoneContactSaved> {
        if (speaker.id.isBlank()) return Result.failure(IllegalArgumentException("Speaker is not saved yet"))
        return repository.save(speaker.toPhoneContact(congregationName))
    }
}
