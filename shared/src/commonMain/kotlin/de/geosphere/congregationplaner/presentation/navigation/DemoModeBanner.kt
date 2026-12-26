package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.demo_banner
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import org.jetbrains.compose.resources.stringResource

/** A quiet line on every page while the signed-in member is in demo mode. */
@Composable
internal fun DemoModeBanner(modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.demo_banner),
        modifier = modifier.fillMaxWidth()
            .background(NightColors.Gold.copy(alpha = HINT_BACKGROUND_ALPHA))
            .padding(horizontal = 16.dp, vertical = 2.dp),
        color = NightColors.OnBackgroundMuted,
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center,
    )
}

private const val HINT_BACKGROUND_ALPHA = 0.06f

@ThemePreviews
@Composable
private fun DemoModeBannerPreview() = PreviewThemeWrapper { DemoModeBanner() }
