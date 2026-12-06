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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton

/**
 * Rückfrage oder Meldung als Leiste, die von unten hereinfährt; die Seite darüber bleibt sichtbar. Mit [isDangerous]
 * ist Bestätigen ein roter [DangerButton]; ohne [dismissText] gibt es nur Bestätigen (Meldung). [enabled] = `false`
 * sperrt Knöpfe, Zurück und das Tippen daneben, solange etwas läuft.
 */
@Composable
fun ConfirmBar(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = "OK",
    dismissText: String? = "Abbrechen",
    isDangerous: Boolean = false,
    enabled: Boolean = true,
) {
    Overlay(OverlayKind.BAR, onDismiss, enabled) {
        Surface(
            color = NightColors.SurfaceRaised,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = NightColors.OnBackground)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = NightColors.OnBackgroundBody)
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissText != null) {
                        TextButton(onClick = onDismiss, enabled = enabled) { Text(dismissText) }
                    }
                    if (isDangerous) {
                        DangerButton(confirmText, onConfirm, enabled = enabled)
                    } else {
                        TextButton(onClick = onConfirm, enabled = enabled) { Text(confirmText) }
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun ConfirmBarPreview() = NightPreviewWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ConfirmBar("Termine tauschen?", "Die beiden Termine tauschen ihre Daten.", {}, {}, confirmText = "Tauschen")
        ConfirmBar(
            "Vortrag löschen?",
            "Vortrag 12 wird endgültig gelöscht.",
            {},
            {},
            confirmText = "Löschen",
            isDangerous = true,
        )
        ConfirmBar("Fehler", "Die Datei konnte nicht gelesen werden.", {}, {}, dismissText = null)
        ConfirmBar("Wird gelöscht …", "Bitte warten.", {}, {}, confirmText = "Löschen", isDangerous = true, enabled = false)
    }
}
