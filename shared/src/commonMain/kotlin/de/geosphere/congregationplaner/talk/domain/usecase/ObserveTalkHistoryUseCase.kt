package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkHistoryEntry
import de.geosphere.congregationplaner.talk.domain.model.talkHistoryOf
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

/** The talk history of the user's congregation, computed from all slots and sorted by talk number. */
@Inject
class ObserveTalkHistoryUseCase(private val repository: TalkScheduleRepository) {
    operator fun invoke(user: AppUser): Flow<List<TalkHistoryEntry>> =
        user.congregation?.let { repository.observeAll(it).map(::talkHistoryOf) } ?: emptyFlow()
}
