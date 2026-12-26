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
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ui_discard
import congregationplaner.uilib.generated.resources.ui_keep_editing
import congregationplaner.uilib.generated.resources.ui_unsaved_message
import congregationplaner.uilib.generated.resources.ui_unsaved_title
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import org.jetbrains.compose.resources.stringResource

/** The guard of the app (in the [OverlayHost]); `null` in previews, there one leaves without confirmation. */
val LocalUnsavedChanges: ProvidableCompositionLocal<UnsavedChangesState?> = staticCompositionLocalOf { null }

/** Registers a form while the call site is in the composition; `null` without a guard (previews). */
@Composable
fun rememberUnsavedForm(isDirty: Boolean): FormEntry? {
    val state = LocalUnsavedChanges.current ?: return null
    val form = remember(state) { state.register() }
    DisposableEffect(form) { onDispose { state.unregister(form) } }
    SideEffect { form.isDirty = isDirty }
    return form
}

/**
 * Leave with confirmation: runs the action immediately or only after "discard" if a registered form has unsaved
 * changes.
 */
@Composable
fun rememberLeave(): (() -> Unit) -> Unit {
    val state = LocalUnsavedChanges.current
    return remember(state) { { leave -> state?.leave(leave) ?: leave() } }
}

/** For an editor: registers it and returns leaving with confirmation (switch entry, create new). */
@Composable
fun rememberFormLeave(isDirty: Boolean): (() -> Unit) -> Unit {
    rememberUnsavedForm(isDirty)
    return rememberLeave()
}

/** The guard's confirmation while a leave is waiting. */
@Composable
internal fun UnsavedChangesPrompt(state: UnsavedChangesState) {
    if (state.pending == null) return
    UnsavedChangesBar(onDiscard = state::discard, onKeepEditing = state::keepEditing)
}

private val BUTTON_HEIGHT = 48.dp

/**
 * Bar from the bottom: changes are not saved; keep editing (then save in the form) or discard (red), both full width
 * one below the other.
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
                    stringResource(Res.string.ui_unsaved_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = NightColors.OnBackground,
                )
                Text(
                    stringResource(Res.string.ui_unsaved_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NightColors.OnBackgroundBody,
                )
                // Stacked in full width: half-width buttons cut off "Weiter bearbeiten" on a phone.
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(stringResource(Res.string.ui_keep_editing), onKeepEditing, Modifier.fillMaxWidth(), height = BUTTON_HEIGHT)
                    DangerButton(stringResource(Res.string.ui_discard), onDiscard, Modifier.fillMaxWidth(), height = BUTTON_HEIGHT)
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
