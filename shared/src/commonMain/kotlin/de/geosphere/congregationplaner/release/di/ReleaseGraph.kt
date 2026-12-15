package de.geosphere.congregationplaner.release.di

import de.geosphere.congregationplaner.release.data.createLastSeenVersionRepository
import de.geosphere.congregationplaner.release.data.currentBuildInfo
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.repository.LastSeenVersionRepository
import de.geosphere.congregationplaner.release.presentation.ReleaseNotesViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
interface ReleaseGraph {
    val releaseNotesViewModel: ReleaseNotesViewModel

    @Provides
    fun provideBuildInfo(): BuildInfo = currentBuildInfo()

    @Provides
    fun provideLastSeenVersionRepository(): LastSeenVersionRepository = createLastSeenVersionRepository()
}
