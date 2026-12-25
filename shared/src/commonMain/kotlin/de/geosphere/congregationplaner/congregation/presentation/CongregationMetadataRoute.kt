package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import de.geosphere.congregationplaner.congregation.di.CongregationMetadataGraph
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph

/** With [ownOnly] the user's own congregation, otherwise the congregations of the circuit [circuitIds]. */
@Composable
internal fun CongregationMetadataRoute(
    currentUser: AppUser,
    ownOnly: Boolean = false,
    circuitIds: List<String>? = null,
) {
    val viewModel = rememberScopedViewModel { createGraph<CongregationMetadataGraph>().congregationMetadataViewModel }
    LaunchedEffect(viewModel, currentUser, ownOnly, circuitIds) {
        viewModel.onCurrentUserChanged(currentUser, ownOnly, circuitIds)
    }
    CongregationMetadataScreen(viewModel)
}
