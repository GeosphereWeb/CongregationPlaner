package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.user.di.UserManagementGraph
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph

@Composable
internal fun UserManagementRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<UserManagementGraph>().userManagementViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    UserManagementScreen(viewModel, currentUser)
}
