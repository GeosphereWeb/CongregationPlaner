package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton

private val PAGE_BUTTON_HEIGHT = 48.dp

/** Die Hauptaktion einer Seite in ihrer Knopfleiste unten: gefüllt, rechts außen. */
@Composable
fun PageConfirmButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    PrimaryButton(text, onClick, enabled = enabled, height = PAGE_BUTTON_HEIGHT)
}

/** Abbrechen oder eine Nebenaktion in der Knopfleiste unten: ruhig, ohne Rahmen. */
@Composable
fun PageCancelButton(onClick: () -> Unit, text: String = "Abbrechen", enabled: Boolean = true) {
    SecondaryButton(text, onClick, enabled = enabled, outlined = false, height = PAGE_BUTTON_HEIGHT)
}

@ThemePreviews
@Composable
private fun PageActionsPreview() = NightPreviewWrapper {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PageCancelButton(onClick = {})
        PageConfirmButton("Speichern", onClick = {})
    }
}
