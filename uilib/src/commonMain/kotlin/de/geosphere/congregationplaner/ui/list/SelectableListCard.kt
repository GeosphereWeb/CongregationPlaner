package de.geosphere.congregationplaner.ui.list

import de.geosphere.congregationplaner.ui.icon.deleteIcon
import de.geosphere.congregationplaner.ui.icon.editIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews

/** Farbliche Hervorhebung eines Listeneintrags: Info (blau) oder Warnung (rötlich). */
enum class CardHighlight {
    None,
    Info,
    Warning,
    ;

    // Getters, not constructor values: the tokens follow the active theme.
    val container: Color?
        get() = when (this) {
            None -> null
            Info -> NightColors.SkyContainer
            Warning -> NightColors.CoralContainer
        }

    val border: Color?
        get() = when (this) {
            None -> null
            Info -> NightColors.Sky
            Warning -> NightColors.Coral
        }
}

/**
 * Listeneintrag einer Listen-/Detailansicht: hervorgehoben, wenn [selected], und mit Löschen-Icon rechts,
 * sofern [canDelete]; mit [onEdit] steht davor ein Bearbeiten-Icon (wenn ein Tipp auf den Eintrag etwas anderes
 * tut). [accent] färbt einen Streifen links, z. B. je Ebene einer Hierarchie. Die Aktionen stehen neben dem Inhalt,
 * damit die Einträge niedrig bleiben. [highlight] hebt den Eintrag farblich mit einem leichten Schein ab. Der fachliche Inhalt kommt aus
 * [content]. [topAction] ist ein weiterer Knopf rechts oben; das Löschen-Icon rückt dann nach unten.
 */
@Composable
@Suppress("LongParameterList")
fun SelectableListCard(
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    actionsEnabled: Boolean,
    canDelete: Boolean,
    onEdit: (() -> Unit)? = null,
    accent: Color? = null,
    highlight: CardHighlight = CardHighlight.None,
    topAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val background = if (selected) NightColors.SurfaceActive else highlight.container ?: NightColors.Surface
    val borderColor = if (selected) NightColors.Lavender else highlight.border ?: NightColors.Border
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(
                highlight.border?.let { glow -> Modifier.shadow(8.dp, shape, ambientColor = glow, spotColor = glow) }
                    ?: Modifier,
            )
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onSelect)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        accent?.let { Box(Modifier.width(4.dp).fillMaxHeight().background(it)) }
        Column(
            Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            content()
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit, enabled = actionsEnabled, modifier = Modifier.size(40.dp)) {
                Icon(editIcon, contentDescription = "Bearbeiten", tint = NightColors.Lavender)
            }
        }
        val delete: @Composable () -> Unit = {
            if (canDelete) {
                IconButton(onClick = onDelete, enabled = actionsEnabled, modifier = Modifier.size(40.dp)) {
                    Icon(deleteIcon, contentDescription = "Löschen", tint = NightColors.Coral)
                }
            }
        }
        if (topAction != null) {
            Column(
                // Mehr Luft zum Kartenrand, damit die beiden Knöpfe nicht am Rand kleben.
                Modifier.fillMaxHeight().padding(vertical = 10.dp, horizontal = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                topAction()
                delete()
            }
        } else {
            delete()
        }
        Spacer(Modifier.width(4.dp))
    }
}

@ThemePreviews
@Composable
private fun SelectableListCardPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SelectableListCard(selected = true, onSelect = {}, onDelete = {}, actionsEnabled = true, canDelete = true) {
            Text("Ausgewählt", style = MaterialTheme.typography.titleMedium)
        }
        SelectableListCard(
            selected = false,
            onSelect = {},
            onDelete = {},
            actionsEnabled = true,
            canDelete = true,
            highlight = CardHighlight.Info,
        ) {
            Text("Diese Woche", style = MaterialTheme.typography.titleMedium)
        }
        SelectableListCard(
            selected = false,
            onSelect = {},
            onDelete = {},
            actionsEnabled = true,
            canDelete = true,
            highlight = CardHighlight.Warning,
        ) {
            Text("Nicht geplant", style = MaterialTheme.typography.titleMedium)
        }
        // Mit weiterem Knopf oben: das Löschen rückt nach unten.
        SelectableListCard(
            selected = false,
            onSelect = {},
            onDelete = {},
            actionsEnabled = true,
            canDelete = true,
            topAction = {
                IconButton(onClick = {}, modifier = Modifier.size(40.dp)) {
                    Icon(editIcon, contentDescription = "Bearbeiten", tint = NightColors.Sky)
                }
            },
        ) {
            Text("Mit zwei Aktionen", style = MaterialTheme.typography.titleMedium)
            Text("Zweite Zeile")
            Text("Dritte Zeile")
        }
    }
}
