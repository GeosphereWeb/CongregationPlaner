package de.geosphere.congregationplaner.ui.appbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.common.topCutoutInset

private val TOUCH_TARGET = 44.dp

/**
 * Top bar of the sub-areas: back arrow, title and optionally a subtitle (e.g. the congregation name).
 * [backDescription] is the description for screen readers, e.g. "Zurück zu Versammlung".
 */
@Composable
fun NightTopBar(
    title: String,
    backIcon: ImageVector,
    backDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(NightColors.HeaderTop, NightColors.HeaderMiddle)))
            .padding(start = 8.dp, end = 8.dp, top = maxOf(8.dp, topCutoutInset()), bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(TOUCH_TARGET)) {
            Icon(backIcon, contentDescription = backDescription, tint = NightColors.OnBackground)
        }
        Column(Modifier.padding(start = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = NightColors.OnBackground)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NightColors.OnBackgroundMuted)
            }
        }
    }
}

/** Tabs below the [NightTopBar]: transparent, indicator in lavender and a fine line below. */
@Composable
fun NightTabRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Scrollable, so long labels are not cut off when a row has three or more tabs.
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier,
        edgePadding = 0.dp,
        containerColor = Color.Transparent,
        contentColor = NightColors.OnBackground,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedIndex),
                height = 3.dp,
                color = NightColors.Lavender,
            )
        },
        divider = { HorizontalDivider(color = NightColors.Border) },
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Tab(
                selected = selected,
                onClick = { onSelect(index) },
                selectedContentColor = NightColors.OnBackground,
                unselectedContentColor = NightColors.OnBackgroundMuted,
                text = {
                    Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                },
            )
        }
    }
}

@ThemePreviews
@Composable
private fun NightTopBarWithTabsPreview() = NightPreviewWrapper {
    Column {
        NightTopBar(
            title = "Vortragsplanung",
            backIcon = ImageVector.Builder("back", 24.dp, 24.dp, 24f, 24f).build(),
            backDescription = "Zurück zu Versammlung",
            onBack = {},
            subtitle = "Berlin-Mitte",
        )
        NightTabRow(
            listOf("Wochenplanung", "Rednerliste", "Vortragshistorie", "Import/Export"),
            selectedIndex = 0,
            onSelect = {},
        )
    }
}
