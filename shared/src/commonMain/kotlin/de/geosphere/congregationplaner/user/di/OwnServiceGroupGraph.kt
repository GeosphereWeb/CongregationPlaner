package de.geosphere.congregationplaner.user.di

import de.geosphere.congregationplaner.user.data.createServiceGroupRepository
import de.geosphere.congregationplaner.user.data.createUserRepository
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import de.geosphere.congregationplaner.user.presentation.servicegroup.OwnServiceGroupViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
interface OwnServiceGroupGraph {
    val ownServiceGroupViewModel: OwnServiceGroupViewModel

    @Provides
    fun provideUserRepository(): UserRepository = createUserRepository()

    @Provides
    fun provideServiceGroupRepository(): ServiceGroupRepository = createServiceGroupRepository()
}
