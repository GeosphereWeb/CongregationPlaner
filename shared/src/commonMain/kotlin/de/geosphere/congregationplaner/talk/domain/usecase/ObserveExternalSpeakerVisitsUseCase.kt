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
 * The visits per external speaker in the user's congregation, computed from all slots (CP-193). The flow keeps running
 * because the first state may come from an incomplete cache (CP-287).
 */
@Inject
class ObserveExternalSpeakerVisitsUseCase(private val repository: TalkScheduleRepository) {
    operator fun invoke(user: AppUser): Flow<Map<String, SpeakerVisits>> =
        user.congregation?.let { repository.observeAll(it).map(::speakerVisitsOf) } ?: emptyFlow()
}
