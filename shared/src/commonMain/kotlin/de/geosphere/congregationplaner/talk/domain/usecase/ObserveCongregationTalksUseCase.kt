package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEmpty

/**
 * The talk list of the country as it applies in the own congregation: talks the congregation has paused carry their
 * [Talk.congregationPause]. Whoever does not see the planning settings gets the list without pauses.
 */
@Inject
class ObserveCongregationTalksUseCase(
    private val catalog: ObserveTalkCatalogUseCase,
    private val settings: ObserveTalkPlanningSettingsUseCase,
) {
    operator fun invoke(user: AppUser): Flow<List<Talk>> =
        combine(catalog(user), settings(user).onEmpty { emit(TalkPlanningSettings()) }) { talks, settings ->
            talks.map { it.copy(congregationPause = settings.talkPauses[it.number]) }
        }
}
