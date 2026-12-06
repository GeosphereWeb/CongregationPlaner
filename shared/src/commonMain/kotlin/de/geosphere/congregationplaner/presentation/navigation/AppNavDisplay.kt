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
 * Der Backstack als [NavDisplay]; jeder Eintrag rendert seine Route mit [content]. Während der Zurück-Geste sind zwei
 * gleichzeitig sichtbar; auf Home liegt nichts darunter, dort greift das System-Zurück.
 */
@Composable
internal fun AppNavDisplay(backStack: List<AppRoute>, onBack: () -> Unit, content: @Composable (AppRoute) -> Unit) {
    // NavDisplay baut die Einträge nur neu, wenn sich der Backstack ändert; ohne den aktuellen Inhalt blieben sie beim
    // Stand ihres Aufbaus stehen (CP-229: Home ohne Rollen nach dem Start).
    val currentContent by rememberUpdatedState(content)
    NavDisplay(
        backStack = backStack,
        onBack = onBack,
        // Tabs und Spalteneinträge tauschen nur den Inhalt; nur die Zurück-Geste zeigt eine Vorschau.
        transitionSpec = { ContentTransform(EnterTransition.None, ExitTransition.None) },
        popTransitionSpec = { ContentTransform(EnterTransition.None, ExitTransition.None) },
        entryProvider = { route -> Nav3Entry(route) { currentContent(route) } },
    )
}
