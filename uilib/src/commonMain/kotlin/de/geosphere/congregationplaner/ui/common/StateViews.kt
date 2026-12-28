package de.geosphere.congregationplaner.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ic_cp_exclamation_circle_duo
import congregationplaner.uilib.generated.resources.ic_cp_information_circle_duo
import congregationplaner.uilib.generated.resources.ic_cp_lock_duo
import congregationplaner.uilib.generated.resources.ui_no_permission
import congregationplaner.uilib.generated.resources.ui_ok
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val BANNER_SHAPE = RoundedCornerShape(8.dp)

/**
 * Empty list or screen: a muted [icon] above the [text], centered; with [actionLabel] a button below that calls
 * [onAction], e.g. to create the first entry.
 */
@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Res.drawable.ic_cp_information_circle_duo,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(48.dp), tint = NightColors.OnBackgroundMuted)
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = NightColors.OnBackgroundBody,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null) SecondaryButton(actionLabel, onAction)
    }
}

/** The screen is not available to the user; shown instead of its content. */
@Composable
fun NoPermissionState(modifier: Modifier = Modifier) =
    EmptyState(stringResource(Res.string.ui_no_permission), modifier, icon = Res.drawable.ic_cp_lock_duo)

/** An error the user has to notice, e.g. a failed save; [onDismiss] hides it. */
@Composable
fun ErrorBanner(message: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth()
            .clip(BANNER_SHAPE)
            .background(NightColors.CoralContainer)
            .border(1.dp, NightColors.CoralBorder, BANNER_SHAPE)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(Res.drawable.ic_cp_exclamation_circle_duo),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = NightColors.Coral,
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = NightColors.OnBackground,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.ui_ok), color = NightColors.Coral) }
    }
}

/** Loading content: a spinner centered in the available width instead of at the top left. */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NightColors.Lavender)
    }
}

@ThemePreviews
@Composable
private fun StateViewsPreview() = NightPreviewWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ErrorBanner("Keine Verbindung.", onDismiss = {})
        EmptyState("Keine offenen Anfragen.", actionLabel = "Anfrage anlegen")
        EmptyState("Noch keine Redner angelegt.")
        NoPermissionState()
        LoadingState()
    }
}
