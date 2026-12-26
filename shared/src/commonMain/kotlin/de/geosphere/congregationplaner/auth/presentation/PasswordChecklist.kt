package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews

/** The rules for a safe password: fulfilled ones with a check mark, missing ones muted with a cross. */
@Composable
internal fun PasswordChecklist(hints: List<PasswordHint>, modifier: Modifier = Modifier) {
    if (hints.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        hints.forEach { hint ->
            val color = if (hint.met) NightColors.Mint else NightColors.OnBackgroundMuted
            Row {
                Text(
                    if (hint.met) "✓" else "✗",
                    Modifier.width(20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                )
                Text(hint.text.resolve(), style = MaterialTheme.typography.bodyMedium, color = color)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun PasswordChecklistPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PasswordChecklist(passwordHints("sonntag"))
        PasswordChecklist(passwordHints("Sonntag+2026"))
        PasswordChecklist(passwordHints("Sonntag!2026"))
    }
}
