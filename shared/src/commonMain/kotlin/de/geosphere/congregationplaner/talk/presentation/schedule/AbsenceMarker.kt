package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_marker
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusTone
import org.jetbrains.compose.resources.stringResource

/** Warns that the persons in [names] are scheduled although they are absent. */
@Composable
internal fun AbsenceMarker(names: List<String>, modifier: Modifier = Modifier) {
    if (names.isEmpty()) return
    Column(modifier) {
        names.forEach { name ->
            Text(
                stringResource(Res.string.absence_marker, name),
                style = MaterialTheme.typography.bodySmall,
                color = StatusTone.Gold.content,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun AbsenceMarkerPreview() = NightPreviewWrapper {
    AbsenceMarker(listOf("Muster, Max", "Berg, Tim"))
}
