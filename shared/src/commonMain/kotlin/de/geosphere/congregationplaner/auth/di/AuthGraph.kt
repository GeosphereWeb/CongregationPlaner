package de.geosphere.congregationplaner.auth.di

import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.auth.data.createConnectivityRepository
import de.geosphere.congregationplaner.auth.domain.repository.ConnectivityRepository
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.auth.presentation.LoginViewModel
import de.geosphere.congregationplaner.auth.presentation.SessionViewModel
import de.geosphere.congregationplaner.auth.presentation.SignInMethodsViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
interface AuthGraph {
    val sessionViewModel: SessionViewModel
    val loginViewModel: LoginViewModel
    val signInMethodsViewModel: SignInMethodsViewModel

    @Provides
    fun provideAuthRepository(): FirebaseAuthRepository = FirebaseAuthManager

    @Provides
    fun provideConnectivityRepository(): ConnectivityRepository = createConnectivityRepository()
}
