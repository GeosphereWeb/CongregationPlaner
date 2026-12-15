package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton

/** Die Wache der App (im [OverlayHost]); `null` in Previews, dort wird ohne Rückfrage verlassen. */
val LocalUnsavedChanges: ProvidableCompositionLocal<UnsavedChangesState?> = staticCompositionLocalOf { null }

/** Meldet ein Formular an, solange die Aufrufstelle in der Komposition ist; `null` ohne Wache (Previews). */
@Composable
fun rememberUnsavedForm(isDirty: Boolean): FormEntry? {
    val state = LocalUnsavedChanges.current ?: return null
    val form = remember(state) { state.register() }
    DisposableEffect(form) { onDispose { state.unregister(form) } }
    SideEffect { form.isDirty = isDirty }
    return form
}

/**
 * Verlassen mit Rückfrage: führt die Aktion sofort aus oder erst nach „Verwerfen“, wenn ein angemeldetes Formular
 * ungespeicherte Änderungen hat.
 */
@Composable
fun rememberLeave(): (() -> Unit) -> Unit {
    val state = LocalUnsavedChanges.current
    return remember(state) { { leave -> state?.leave(leave) ?: leave() } }
}

/** Für einen Editor: meldet ihn an und gibt das Verlassen mit Rückfrage zurück (Eintrag wechseln, neu anlegen). */
@Composable
fun rememberFormLeave(isDirty: Boolean): (() -> Unit) -> Unit {
    rememberUnsavedForm(isDirty)
    return rememberLeave()
}

/** Die Rückfrage der Wache, solange ein Verlassen wartet. */
@Composable
internal fun UnsavedChangesPrompt(state: UnsavedChangesState) {
    if (state.pending == null) return
    UnsavedChangesBar(onDiscard = state::discard, onKeepEditing = state::keepEditing)
}

private val BUTTON_HEIGHT = 48.dp

/**
 * Leiste von unten: Änderungen sind nicht gespeichert; Weiter bearbeiten (dann im Formular speichern) oder Verwerfen
 * (rot), beide in voller Breite untereinander.
 */
@Composable
fun UnsavedChangesBar(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    Overlay(OverlayKind.BAR, onKeepEditing, enabled = true) {
        Surface(color = NightColors.SurfaceRaised, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Änderungen nicht gespeichert",
                    style = MaterialTheme.typography.titleMedium,
                    color = NightColors.OnBackground,
                )
                Text(
                    "Speichere deine Änderungen, sonst gehen sie verloren.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NightColors.OnBackgroundBody,
                )
                // Stacked in full width: half-width buttons cut off "Weiter bearbeiten" on a phone.
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Weiter bearbeiten", onKeepEditing, Modifier.fillMaxWidth(), height = BUTTON_HEIGHT)
                    DangerButton("Verwerfen", onDiscard, Modifier.fillMaxWidth(), height = BUTTON_HEIGHT)
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun UnsavedChangesBarPreview() = NightPreviewWrapper {
    UnsavedChangesBar(onDiscard = {}, onKeepEditing = {})
}
