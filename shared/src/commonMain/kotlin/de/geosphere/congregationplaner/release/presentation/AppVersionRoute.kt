package de.geosphere.congregationplaner.release.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.release.di.ReleaseGraph
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph

@Composable
internal fun AppVersionRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<ReleaseGraph>().appVersionViewModel }
    val state by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    AppVersionContent(
        state,
        AppVersionActions(
            onMinVersionChange = viewModel::onMinVersionChange,
            onDownloadUrlChange = viewModel::onDownloadUrlChange,
            onTestLink = { viewModel.onLinkTested(runCatching { uriHandler.openUri(state.link) }) },
            onSave = viewModel::requestSave,
            onConfirmSave = viewModel::confirmSave,
            onDismissConfirm = viewModel::dismissConfirm,
            onDismissError = viewModel::dismissError,
        ),
    )
}
