package de.geosphere.congregationplaner.ui.button

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ui_close
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import org.jetbrains.compose.resources.stringResource

/** Space below the last list entry so that the [SpeedDialFab] does not cover it (FAB 56 dp + 2 × 16 dp margin). */
val FabClearance = 88.dp

/**
 * Distance of a FAB to the panel that itself has 16 dp margin; together 32 dp as in the week planning. If the FAB is
 * outside such a panel, choose twice as much.
 */
val SpeedDialFabEdgePadding = 16.dp

/** A labelled button in the menu of the [SpeedDialFab]. */
data class SpeedDialItem(val label: String, val onClick: () -> Unit)

/**
 * Lavender FAB that unfolds labelled buttons ([items], top to bottom) above it so that it is clear what it does. The
 * "+" turns into "×"; a second tap or choosing a button closes it again. While [enabled] is `false` (e.g. while saving)
 * the menu stays closed.
 */
@Composable
fun SpeedDialFab(
    items: List<SpeedDialItem>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val open = expanded && enabled
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (open) {
            items.forEach { item ->
                // In the strong purple of the other buttons so that they are recognisable as buttons.
                ExtendedFloatingActionButton(
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                    containerColor = NightColors.Primary,
                    contentColor = NightColors.OnBackground,
                    icon = { Icon(addIcon, contentDescription = null) },
                    text = { Text(item.label) },
                )
            }
        }
        // Light lavender instead of the dark primaryContainer so that the FAB stands out from the background.
        FloatingActionButton(
            onClick = { if (enabled) expanded = !expanded },
            containerColor = NightColors.Lavender,
            contentColor = NightColors.HeaderTop,
        ) {
            Icon(
                addIcon,
                contentDescription = if (open) stringResource(Res.string.ui_close) else contentDescription,
                modifier = Modifier.rotate(if (open) OPEN_ROTATION else 0f),
            )
        }
    }
}

/** Plain „+“ FAB without a menu, in the same lavender as the [SpeedDialFab]; ignores taps while [enabled] is `false`. */
@Composable
fun AddFab(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FloatingActionButton(
        onClick = { if (enabled) onClick() },
        modifier = modifier,
        containerColor = NightColors.Lavender,
        contentColor = NightColors.HeaderTop,
    ) {
        Icon(addIcon, contentDescription = contentDescription)
    }
}

private const val OPEN_ROTATION = 45f

// The plus from the Material Symbols (Apache 2.0).
private val addIcon = ImageVector.Builder(
    name = "add",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = addPathNodes("M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"),
    fill = SolidColor(Color.Black),
).build()

@ThemePreviews
@Composable
private fun SpeedDialFabPreview() = NightPreviewWrapper {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SpeedDialFab(
            items = listOf(SpeedDialItem("Alle Termine 2026 anlegen") {}, SpeedDialItem("Termin anlegen") {}),
            contentDescription = "Termine anlegen",
        )
        AddFab(onClick = {}, contentDescription = "Redner hinzufügen")
    }
}
