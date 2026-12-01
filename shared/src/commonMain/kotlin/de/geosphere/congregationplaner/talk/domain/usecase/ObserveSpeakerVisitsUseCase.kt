package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.memberVisitsOf
import de.geosphere.congregationplaner.talk.domain.model.speakerVisitsOf
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take

/** Die Besuche externer ([external]) und eigener Redner ([members]) je ID. */
data class SpeakerVisitIndex(
    val external: Map<String, SpeakerVisits> = emptyMap(),
    val members: Map<String, SpeakerVisits> = emptyMap(),
)

/**
 * Die Besuche aller Redner, wie [ObserveExternalSpeakerVisitsUseCase] nur einmal gelesen (Firestore-Kontingent,
 * CP-189).
 */
@Inject
class ObserveSpeakerVisitsUseCase(private val repository: TalkScheduleRepository) {
    operator fun invoke(user: AppUser): Flow<SpeakerVisitIndex> = user.congregation?.let { congregation ->
        repository.observeAll(congregation).take(1).map { SpeakerVisitIndex(speakerVisitsOf(it), memberVisitsOf(it)) }
    } ?: emptyFlow()
}
