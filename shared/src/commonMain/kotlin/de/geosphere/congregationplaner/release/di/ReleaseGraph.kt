package de.geosphere.congregationplaner.release.di

import de.geosphere.congregationplaner.release.data.createLastSeenVersionRepository
import de.geosphere.congregationplaner.release.data.createReleaseRequirementCache
import de.geosphere.congregationplaner.release.data.createReleaseRequirementRepository
import de.geosphere.congregationplaner.release.data.currentBuildInfo
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.repository.LastSeenVersionRepository
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementCache
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import de.geosphere.congregationplaner.release.domain.usecase.GetCachedRequiredUpdateUseCase
import de.geosphere.congregationplaner.release.presentation.AppVersionViewModel
import de.geosphere.congregationplaner.release.presentation.ReleaseNotesViewModel
import de.geosphere.congregationplaner.release.presentation.RequiredUpdateViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraph

@DependencyGraph
interface ReleaseGraph {
    val releaseNotesViewModel: ReleaseNotesViewModel
    val appVersionViewModel: AppVersionViewModel
    val requiredUpdateViewModel: RequiredUpdateViewModel
    val getCachedRequiredUpdate: GetCachedRequiredUpdateUseCase

    @Provides
    fun provideBuildInfo(): BuildInfo = currentBuildInfo()

    @Provides
    fun provideLastSeenVersionRepository(): LastSeenVersionRepository = createLastSeenVersionRepository()

    @Provides
    fun provideReleaseRequirementRepository(): ReleaseRequirementRepository = createReleaseRequirementRepository()

    @Provides
    fun provideReleaseRequirementCache(): ReleaseRequirementCache = createReleaseRequirementCache()
}

/** For the root of the app and the background check of the Android app. */
fun createReleaseGraph(): ReleaseGraph = createGraph<ReleaseGraph>()
