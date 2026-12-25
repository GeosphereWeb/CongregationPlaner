package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEmpty

/**
 * The slots from which the selection of speakers and talks builds its suggestions: only from the cut-off date on
 * ([TalkPlanningSettings.slotsNeededFrom], ADR-0057). If the cut-off date changes, they are reloaded.
 */
@Inject
class ObservePlanningSlotsUseCase(
    private val repository: TalkScheduleRepository,
    private val settings: ObserveTalkPlanningSettingsUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(user: AppUser): Flow<List<TalkSlot>> = user.congregation?.let { congregation ->
        settings(user).onEmpty { emit(TalkPlanningSettings()) }
            .map { it.slotsNeededFrom }
            .distinctUntilChanged()
            .flatMapLatest { from -> repository.observeAll(congregation, from) }
    } ?: emptyFlow()
}
