package de.geosphere.congregationplaner.organization.presentation.selection

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.select_step_access
import congregationplaner.shared.generated.resources.select_subtitle
import congregationplaner.shared.generated.resources.select_title
import congregationplaner.shared.generated.resources.sign_out
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.header.NightScreen
import de.geosphere.congregationplaner.ui.header.PanelTitle
import org.jetbrains.compose.resources.stringResource

/** For users already signed in whose congregation is not fixed yet (e.g. after an update). */
@Composable
fun CongregationRequiredScreen(onSignOut: () -> Unit, selector: @Composable () -> Unit) {
    val title = stringResource(Res.string.select_title)
    NightScreen(stepLabel = stringResource(Res.string.select_step_access), current = title) {
        PanelTitle(title, stringResource(Res.string.select_subtitle))
        Spacer(Modifier.height(14.dp))
        selector()
        Spacer(Modifier.weight(1f))
        SecondaryButton(
            text = stringResource(Res.string.sign_out),
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
            outlined = false,
        )
    }
}

@ThemePreviews
@Composable
private fun CongregationRequiredScreenPreview() = NightPhonePreview {
    CongregationRequiredScreen(onSignOut = {}) { Text("Auswahl der Versammlung") }
}
