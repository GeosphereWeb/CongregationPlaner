package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_choose_anyway
import congregationplaner.shared.generated.resources.login_global_hint
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.header.NightScreen
import org.jetbrains.compose.resources.stringResource

/** Step 2 for global admins: sign-in without a congregation, with the way back to the selection. */
@Composable
internal fun GlobalLoginHint(onChooseCongregation: () -> Unit) {
    Text(
        text = stringResource(Res.string.login_global_hint),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        style = nightTextStyle(13.sp, color = NightColors.OnBackgroundMuted),
    )
    SecondaryButton(
        text = stringResource(Res.string.login_choose_anyway),
        onClick = onChooseCongregation,
        modifier = Modifier.fillMaxWidth(),
        outlined = false,
    )
    Spacer(Modifier.height(14.dp))
}

@ThemePreviews
@Composable
private fun GlobalLoginHintPreview() = NightPhonePreview {
    NightScreen(stepLabel = "SCHRITT 2 / 2", current = "Globale Verwaltung") {
        GlobalLoginHint(onChooseCongregation = {})
    }
}
