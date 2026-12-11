package de.geosphere.congregationplaner.talk.di

import de.geosphere.congregationplaner.talk.data.createTalkCatalogRepository
import de.geosphere.congregationplaner.talk.data.createTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.presentation.congregationtalks.CongregationTalksViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
interface CongregationTalksGraph {
    val congregationTalksViewModel: CongregationTalksViewModel

    @Provides
    fun provideTalkCatalogRepository(): TalkCatalogRepository = createTalkCatalogRepository()

    // Die abgeschalteten Vorträge stehen in den Planungseinstellungen der Versammlung.
    @Provides
    fun provideTalkPlanningSettingsRepository(): TalkPlanningSettingsRepository = createTalkPlanningSettingsRepository()
}
