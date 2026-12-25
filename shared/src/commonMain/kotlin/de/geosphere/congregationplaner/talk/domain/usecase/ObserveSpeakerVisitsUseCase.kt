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

/** The visits of external ([external]) and own speakers ([members]) per ID. */
data class SpeakerVisitIndex(
    val external: Map<String, SpeakerVisits> = emptyMap(),
    val members: Map<String, SpeakerVisits> = emptyMap(),
)

/** The visits of all speakers, observed continuously like [ObserveExternalSpeakerVisitsUseCase]. */
@Inject
class ObserveSpeakerVisitsUseCase(private val repository: TalkScheduleRepository) {
    operator fun invoke(user: AppUser): Flow<SpeakerVisitIndex> = user.congregation?.let { congregation ->
        repository.observeAll(congregation).map { SpeakerVisitIndex(speakerVisitsOf(it), memberVisitsOf(it)) }
    } ?: emptyFlow()
}
