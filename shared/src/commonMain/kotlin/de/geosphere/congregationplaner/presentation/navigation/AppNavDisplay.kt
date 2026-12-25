package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.NavEntry as Nav3Entry

/**
 * The back stack as [NavDisplay]; every entry renders its route with [content]. During the back gesture two are
 * visible at once; nothing lies below Home, system back applies there.
 */
@Composable
internal fun AppNavDisplay(backStack: List<AppRoute>, onBack: () -> Unit, content: @Composable (AppRoute) -> Unit) {
    // NavDisplay rebuilds the entries only when the back stack changes; without the current content they would stay at
    // the
    // state of their creation (CP-229: home without roles after start).
    val currentContent by rememberUpdatedState(content)
    NavDisplay(
        backStack = backStack,
        onBack = onBack,
        // Tabs and column entries only swap the content; only the back gesture shows a preview.
        transitionSpec = { ContentTransform(EnterTransition.None, ExitTransition.None) },
        popTransitionSpec = { ContentTransform(EnterTransition.None, ExitTransition.None) },
        entryProvider = { route -> Nav3Entry(route) { currentContent(route) } },
    )
}
