package de.geosphere.congregationplaner.user.presentation.servicegroup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.user.di.OwnServiceGroupGraph
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph

@Composable
internal fun OwnServiceGroupRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<OwnServiceGroupGraph>().ownServiceGroupViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    val state by viewModel.uiState.collectAsState()
    OwnServiceGroupContent(state, onDismissError = viewModel::dismissError)
}
