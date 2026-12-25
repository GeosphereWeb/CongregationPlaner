@file:Suppress("MagicNumber")

package de.geosphere.congregationplaner.ui.header

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.common.topCutoutInset

private val FADE_ALPHAS = listOf(0.3f, 0.55f)

/** Grading of the already completed lines: the newest is the most distinct. */
internal fun fadeAlphas(count: Int): List<Float> = FADE_ALPHAS.takeLast(count)

/**
 * Header area in teleprompter style: app name and step indicator at the top, below the completed steps faded out and
 * the
 * current step highlighted between two lines. [compact] reduces the spacing for the overviews of the signed-in app.
 */
@Composable
fun TeleprompterHeader(
    stepLabel: String,
    current: String,
    modifier: Modifier = Modifier,
    previous: List<String> = emptyList(),
    compact: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth().background(NightColors.headerBrush)
            .drawBehind { drawRect(NightColors.headerGlowBrush(size)) }
            .padding(
                start = if (compact) 20.dp else 24.dp,
                end = if (compact) 20.dp else 24.dp,
                top = maxOf(if (compact) 8.dp else 20.dp, topCutoutInset()),
                bottom = if (compact) 12.dp else 20.dp,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 6.dp else 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(NightColors.Lavender, CircleShape))
                Text("Congregation Planer", style = nightTextStyle(17.sp, FontWeight.Bold, letterSpacing = (-0.17).sp))
            }
            Text(
                text = stepLabel,
                style = nightTextStyle(
                    12.sp,
                    color = NightColors.OnBackgroundMuted,
                    monospace = true,
                    letterSpacing = 0.48.sp,
                ),
            )
        }
        Column(modifier = Modifier.padding(top = if (compact) 8.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val lines = previous.takeLast(FADE_ALPHAS.size)
            val alphas = fadeAlphas(lines.size)
            lines.forEachIndexed { index, text ->
                Text(text, style = nightTextStyle(20.sp), modifier = Modifier.alpha(alphas[index]))
            }
            Column {
                HorizontalDivider(color = NightColors.Lavender.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayMarker()
                    Text(current, style = nightTextStyle(26.sp, FontWeight.Medium, letterSpacing = (-0.52).sp))
                }
                HorizontalDivider(color = NightColors.Lavender.copy(alpha = 0.4f))
            }
        }
    }
}

@Composable
private fun PlayMarker() {
    Canvas(Modifier.size(14.dp)) {
        val unit = size.width / 24f
        val path = Path().apply {
            moveTo(7f * unit, 4f * unit)
            lineTo(20f * unit, 12f * unit)
            lineTo(7f * unit, 20f * unit)
            close()
        }
        drawPath(path, NightColors.Lavender)
    }
}

/**
 * Content area below the [TeleprompterHeader] with rounded top-left corner. Scrolls when space is short; children with
 * `weight(1f)` fill the remaining height, so actions can be anchored at the bottom. With `scrollable = false` the area
 * does not scroll and the content gets the fixed height; this is for content that scrolls itself (e.g. lists).
 */
@Composable
fun NightPanel(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().background(NightColors.HeaderBottom)) {
        val minHeight = maxHeight
        Column(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 40.dp))
                .background(NightColors.Background).then(
                    if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier,
                ),
        ) {
            Column(
                modifier = (if (scrollable) Modifier.heightIn(min = minHeight) else Modifier.fillMaxSize())
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
                content = content,
            )
        }
    }
}

/** Heading with subtitle at the start of a [NightPanel]. */
@Composable
fun PanelTitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = nightTextStyle(28.sp, FontWeight.Bold, letterSpacing = (-0.56).sp))
        Text(subtitle, style = nightTextStyle(15.sp, color = NightColors.OnBackgroundMuted))
    }
}

/**
 * Frame of the sign-in screens: [TeleprompterHeader] above a [NightPanel], on large windows centred at 480 dp width and
 * above the keyboard.
 */
@Composable
fun NightScreen(
    stepLabel: String,
    current: String,
    modifier: Modifier = Modifier,
    previous: List<String> = emptyList(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().background(NightColors.Background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = 480.dp).fillMaxHeight().imePadding()) {
            TeleprompterHeader(stepLabel = stepLabel, current = current, previous = previous)
            NightPanel(modifier = Modifier.weight(1f), content = content)
        }
    }
}

@ThemePreviews
@Composable
private fun TeleprompterHeaderPreview() = NightPreviewWrapper {
    Column(Modifier.size(width = 390.dp, height = 420.dp)) {
        TeleprompterHeader(
            stepLabel = "SCHRITT 2 / 2",
            current = "Berlin-Mitte",
            previous = listOf("EMEA · Europa · Mitteleuropa", "Kreis 609a"),
        )
        NightPanel(Modifier.weight(1f)) {
            Text("Anmelden", style = nightTextStyle(28.sp, FontWeight.Bold))
        }
    }
}
