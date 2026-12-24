package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.speakerVisitsOf
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

/**
 * Die Besuche je externem Redner in der Versammlung des Nutzers, aus allen Terminen berechnet (CP-193). Der Flow
 * läuft weiter, weil der erste Stand aus einem unvollständigen Zwischenspeicher kommen kann (CP-287).
 */
@Inject
class ObserveExternalSpeakerVisitsUseCase(private val repository: TalkScheduleRepository) {
    operator fun invoke(user: AppUser): Flow<Map<String, SpeakerVisits>> =
        user.congregation?.let { repository.observeAll(it).map(::speakerVisitsOf) } ?: emptyFlow()
}
