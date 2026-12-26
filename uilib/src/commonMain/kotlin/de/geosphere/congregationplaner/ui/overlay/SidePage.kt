package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ui_close
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.appbar.NightTopBar
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.icon.arrowBackIcon
import org.jetbrains.compose.resources.stringResource

/**
 * Page that slides in from the right and slides out to the right on closing; replaces dialogs. The arrow at the top,
 * system back and Esc call [onDismiss] while [enabled] applies. [content] scrolls itself; [actions] are in a row at the
 * bottom above the keyboard. [errorMessage] is a banner below the header because the page covers the error message of
 * the screen below. With [hasUnsavedChanges] (a form) closing asks first.
 */
@Composable
@Suppress("LongParameterList")
fun SidePage(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    hasUnsavedChanges: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val form = rememberUnsavedForm(hasUnsavedChanges)
    val unsavedChanges = LocalUnsavedChanges.current
    val close = { if (form != null && unsavedChanges != null) unsavedChanges.leave(form, onDismiss) else onDismiss() }
    Overlay(OverlayKind.PAGE, close, enabled) {
        SidePageBody(title, close, modifier, enabled, errorMessage, onDismissError, actions, content)
    }
}

@Composable
private fun SidePageBody(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    actions: (@Composable RowScope.() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier.fillMaxSize(), color = NightColors.Background) {
        // The whole page moves out of the way of the keyboard, even without a button row (e.g. the slot editor).
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            NightTopBar(
                title = title,
                backIcon = arrowBackIcon,
                backDescription = stringResource(Res.string.ui_close),
                onBack = { if (enabled) onDismiss() },
            )
            errorMessage?.let { ErrorBanner(it, onDismissError, Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) }
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), content = content)
            if (actions != null) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SidePagePreview() = NightPreviewWrapper {
    SidePage(
        title = "Redner wählen",
        onDismiss = {},
        actions = {
            PageCancelButton(onClick = {})
            PageConfirmButton("Übernehmen", onClick = {})
        },
    ) {
        Text("Muster, Max")
        Text("Beispiel, Tim")
    }
}

@ThemePreviews
@Composable
private fun SidePageLockedPreview() = NightPreviewWrapper {
    SidePage(title = "Grafik umbenennen", onDismiss = {}, enabled = false) {
        Text("Wird gespeichert …")
    }
}

@ThemePreviews
@Composable
private fun SidePageErrorPreview() = NightPreviewWrapper {
    SidePage(title = "Termin bearbeiten", onDismiss = {}, errorMessage = "Keine Verbindung zum Server.") {
        Text("Termin am So, 08.11.2026")
    }
}
