package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEmpty

/**
 * Die Vortragsliste des Landes, wie sie in der eigenen Versammlung gilt: Vorträge, die die Versammlung pausiert hat,
 * tragen ihre [Talk.congregationPause]. Wer die Planungseinstellungen nicht sieht, bekommt die Liste ohne Pausen.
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
