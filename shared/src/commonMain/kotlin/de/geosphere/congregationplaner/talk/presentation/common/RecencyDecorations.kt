package de.geosphere.congregationplaner.talk.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.recency_blocked
import congregationplaner.shared.generated.resources.talk_blocked_notice
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.RecencyLevel
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.RecencyPalette
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.recencyPalette
import de.geosphere.congregationplaner.ui.icon.lockIcon
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** The colour of a level of the "how long ago" scale (CP-191). */
fun RecencyPalette.colorOf(level: RecencyLevel): Color = when (level) {
    RecencyLevel.RECENT -> recent
    RecencyLevel.ONE_TO_TWO_YEARS -> oneToTwo
    RecencyLevel.TWO_TO_FOUR_YEARS -> twoToFour
    RecencyLevel.FOUR_TO_SIX_YEARS -> fourToSix
    RecencyLevel.OVER_SIX_YEARS -> overSix
    RecencyLevel.NEVER -> never
}

/** Today's date; changes after midnight even while the display is open (CP-192). */
@Composable
internal fun rememberToday(): LocalDate {
    val days = remember { todayFlow() }
    return days.collectAsState(remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }).value
}

private const val CHIP_FILL_ALPHA = 0.18f
private const val LOCK_ICON_SCALE = 0.7f

/** Narrow colour stripe on the left of a row; "never given" only as outline. */
@Composable
internal fun RecencyStripe(level: RecencyLevel, modifier: Modifier = Modifier) {
    val color = recencyPalette().colorOf(level)
    val shape = RoundedCornerShape(3.dp)
    val base = modifier.width(6.dp).fillMaxHeight()
    Box(
        if (level == RecencyLevel.NEVER) base.border(1.dp, color, shape) else base.background(color, shape),
    )
}

/** Chip with distance and count, e.g. "vor 5 J. · 2×", in the colour of the level. */
@Composable
internal fun RecencyChip(badge: RecencyBadge) {
    val color = recencyPalette().colorOf(badge.level)
    val shape = RoundedCornerShape(6.dp)
    Text(
        badge.label.resolve(),
        color = color,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .background(color.copy(alpha = CHIP_FILL_ALPHA), shape)
            .border(BorderStroke(1.dp, color), shape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * Heatmap tile with the talk number; blocked talks ([blocked]) keep their colour and carry a lock, the selected tile
 * is outlined. [description] names talk and distance in words so that the level is not only in the colour.
 */
@Composable
internal fun RecencyTile(
    number: Int,
    level: RecencyLevel,
    description: String,
    blocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = recencyPalette()
    val color = palette.colorOf(level)
    val shape = RoundedCornerShape(6.dp)
    val never = level == RecencyLevel.NEVER
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .aspectRatio(1f)
            .semantics { contentDescription = description }
            .clip(shape)
            .background(if (never) Color.Transparent else color, shape)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onBackground else color,
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        Text(
            "$number",
            color = if (never) color else palette.onTile,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
        )
        if (blocked) LockBadge(Modifier.align(Alignment.TopEnd).padding(2.dp))
    }
}

/**
 * Lock on a circle in the background colour so that it is readable on every level of the scale; [contentDescription]
 * only where no text next to it says "gesperrt".
 */
@Composable
internal fun LockBadge(modifier: Modifier = Modifier, size: Dp = 16.dp, contentDescription: String? = null) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).background(MaterialTheme.colorScheme.background, CircleShape),
    ) {
        Icon(
            lockIcon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(size * LOCK_ICON_SCALE),
        )
    }
}

/** Hint in the details of a talk: not free for planning today, with reason and period ([reason]). */
@Composable
internal fun BlockedNotice(reason: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        LockBadge()
        Text(stringResource(Res.string.talk_blocked_notice, reason), fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Legend of the scale in the look of the tiles: per level a coloured square ("never" as outline) with text, finally the
 * lock for blocked talks; this way the tiles are readable without colour vision too.
 */
@Composable
internal fun RecencyLegend() {
    val palette = recencyPalette()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        recencyLegend().forEach { badge ->
            val color = palette.colorOf(badge.level)
            val shape = RoundedCornerShape(3.dp)
            LegendEntry(badge.label.resolve()) {
                val square = Modifier.size(14.dp)
                Box(
                    if (badge.level == RecencyLevel.NEVER) {
                        square.border(1.dp, color, shape)
                    } else {
                        square.background(color, shape)
                    },
                )
            }
        }
        LegendEntry(stringResource(Res.string.recency_blocked)) { LockBadge() }
    }
}

@Composable
private fun LegendEntry(label: String, mark: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        mark()
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private val previewToday = LocalDate(2026, 11, 25)
private val previewDays = listOf(
    LocalDate(2026, 12, 6),
    LocalDate(2025, 3, 2),
    LocalDate(2023, 6, 4),
    LocalDate(2021, 11, 2),
    LocalDate(2018, 5, 6),
    null,
)

@ThemePreviews
@Composable
private fun RecencyDecorationsPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RecencyLegend()
        BlockedNotice(TalkPause(to = LocalDate(2027, 5, 31)).text().resolve())
        previewDays.forEach { day ->
            val badge = recencyBadgeOf(day, if (day == null) 0 else 2, previewToday)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(32.dp),
            ) {
                RecencyStripe(badge.level)
                RecencyChip(badge)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            previewDays.forEachIndexed { index, day ->
                Box(Modifier.width(44.dp)) {
                    val badge = recencyBadgeOf(day, 1, previewToday)
                    RecencyTile(
                        number = index + 1,
                        level = badge.level,
                        description = badge.tileDescription(index + 1).resolve(),
                        blocked = index == 2 || index == 5,
                        selected = index == 3,
                        onClick = {},
                    )
                }
            }
        }
    }
}
