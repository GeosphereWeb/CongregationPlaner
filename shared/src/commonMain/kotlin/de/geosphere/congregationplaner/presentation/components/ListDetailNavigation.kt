package de.geosphere.congregationplaner.presentation.components

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import de.geosphere.congregationplaner.ui.overlay.rememberLeave

/** State of a list/detail view that [rememberListDetailNavigation] needs. */
interface ListDetailState {
    /** `true` while an entry is open in the detail. */
    val hasDetail: Boolean
    val isSaving: Boolean

    /** Only its presence matters here. */
    val errorMessage: Any?
}

/**
 * Keeps the navigation of a list/detail view in sync with [state]: an opened entry shows the detail, system back (with
 * a confirmation for unsaved changes) and a successful save call [onClose] on small screens (one column).
 * On large screens list and detail are side by side, there is nothing to navigate.
 */
@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun rememberListDetailNavigation(
    state: ListDetailState,
    onClose: () -> Unit,
    /** Leaves after a successful save; a screen with a second form asks before closing. */
    onSaved: () -> Unit = onClose,
): ThreePaneScaffoldNavigator<Nothing> {
    val hasDetail = state.hasDetail
    val isSaving = state.isSaving
    val hasError = state.errorMessage != null
    val navigator = rememberListDetailPaneScaffoldNavigator<Nothing>(
        scaffoldDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo()).withoutAutoFocus(),
        initialDestinationHistory = listOf(ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.List)),
    )
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val leave = rememberLeave()
    // The scaffold itself does not intercept system back; without this, back would leave the whole area.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = closesDetailOnBack(singlePane, hasDetail),
        onBackCompleted = { leave(onClose) },
    )

    LaunchedEffect(hasDetail, singlePane) {
        if (!singlePane) return@LaunchedEffect
        if (hasDetail) {
            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail)
        } else if (navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.Detail) {
            navigator.navigateBack()
        }
    }
    // System back in the scaffold means: close the detail
    LaunchedEffect(navigator.currentDestination?.pane) {
        if (singlePane && navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.List && hasDetail) onClose()
    }
    // After a successful save back to the list if it would otherwise be covered
    var wasSaving by remember { mutableStateOf(false) }
    LaunchedEffect(isSaving) {
        val saveFinished = wasSaving && !isSaving
        if (saveFinished && !hasError && singlePane) onSaved()
        wasSaving = isSaving
    }
    return navigator
}

/** System back closes the detail while it covers the list on small screens. */
internal fun closesDetailOnBack(singlePane: Boolean, hasDetail: Boolean): Boolean = singlePane && hasDetail

/**
 * Without this the scaffold would focus the new pane on every pane change; Compose then passes the focus to the first
 * text field (search field of the list, first field in the detail) and the keyboard opens.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun PaneScaffoldDirective.withoutAutoFocus() = PaneScaffoldDirective(
    maxHorizontalPartitions = maxHorizontalPartitions,
    horizontalPartitionSpacerSize = horizontalPartitionSpacerSize,
    maxVerticalPartitions = maxVerticalPartitions,
    verticalPartitionSpacerSize = verticalPartitionSpacerSize,
    defaultPanePreferredWidth = defaultPanePreferredWidth,
    defaultPanePreferredHeight = defaultPanePreferredHeight,
    excludedBounds = excludedBounds,
    shouldAutoFocusCurrentDestination = false,
)
