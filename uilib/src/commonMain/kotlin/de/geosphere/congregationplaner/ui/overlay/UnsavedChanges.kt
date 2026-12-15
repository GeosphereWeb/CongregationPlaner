package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton

/** Die Wache der App (im [OverlayHost]); `null` in Previews, dort wird ohne Rückfrage verlassen. */
val LocalUnsavedChanges: ProvidableCompositionLocal<UnsavedChangesState?> = staticCompositionLocalOf { null }

/** Meldet ein Formular an, solange die Aufrufstelle in der Komposition ist; `null` ohne Wache oder ohne [changes]. */
@Composable
fun rememberUnsavedForm(changes: FormChanges?): FormEntry? {
    val state = LocalUnsavedChanges.current ?: return null
    val form = remember(state) { state.register() }
    DisposableEffect(form) { onDispose { state.unregister(form) } }
    SideEffect { form.changes = changes ?: FormChanges(isDirty = false, canSave = false, onSave = {}) }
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

/** Für einen Editor: meldet [changes] an und gibt das Verlassen mit Rückfrage zurück (Eintrag wechseln, neu anlegen). */
@Composable
fun rememberFormLeave(changes: FormChanges): (() -> Unit) -> Unit {
    rememberUnsavedForm(changes)
    return rememberLeave()
}

/** Die Rückfrage der Wache, solange ein Verlassen wartet. */
@Composable
internal fun UnsavedChangesPrompt(state: UnsavedChangesState) {
    val pending = state.pending ?: return
    UnsavedChangesBar(
        canSave = pending.form.changes.canSave,
        onSave = state::save,
        onDiscard = state::discard,
        onKeepEditing = state::keepEditing,
    )
}

/** Leiste von unten: Änderungen sind nicht gespeichert; Speichern, Verwerfen (rot) oder Weiter bearbeiten. */
@Composable
fun UnsavedChangesBar(canSave: Boolean, onSave: () -> Unit, onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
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
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onKeepEditing) { Text("Weiter bearbeiten") }
                    DangerButton("Verwerfen", onDiscard)
                    TextButton(onClick = onSave, enabled = canSave) { Text("Speichern") }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun UnsavedChangesBarPreview() = NightPreviewWrapper {
    UnsavedChangesBar(canSave = true, onSave = {}, onDiscard = {}, onKeepEditing = {})
}

@ThemePreviews
@Composable
private fun UnsavedChangesBarInvalidPreview() = NightPreviewWrapper {
    UnsavedChangesBar(canSave = false, onSave = {}, onDiscard = {}, onKeepEditing = {})
}
