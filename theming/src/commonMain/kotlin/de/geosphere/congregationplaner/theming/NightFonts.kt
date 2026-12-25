package de.geosphere.congregationplaner.theming

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import congregationplaner.theming.generated.resources.Res
import congregationplaner.theming.generated.resources.jetbrains_mono_medium
import congregationplaner.theming.generated.resources.space_grotesk_bold
import congregationplaner.theming.generated.resources.space_grotesk_medium
import congregationplaner.theming.generated.resources.space_grotesk_regular
import org.jetbrains.compose.resources.Font

/** Body text and headings (400/500/700). */
@Composable
fun spaceGroteskFamily(): FontFamily = FontFamily(
    Font(Res.font.space_grotesk_regular, FontWeight.Normal),
    Font(Res.font.space_grotesk_medium, FontWeight.Medium),
    Font(Res.font.space_grotesk_bold, FontWeight.Bold),
)

/** Labels, step indicator and inputs with technical content (500). */
@Composable
fun jetBrainsMonoFamily(): FontFamily = FontFamily(
    Font(Res.font.jetbrains_mono_medium, FontWeight.Medium),
)

/**
 * Text style in the night blue design; [Color.Unspecified] takes the content colour of the parent (e.g. in buttons).
 */
@Composable
fun nightTextStyle(
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    color: Color = NightColors.OnBackground,
    monospace: Boolean = false,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
): TextStyle = TextStyle(
    fontFamily = when {
        !NightColors.palette.brandFonts -> FontFamily.Default
        monospace -> jetBrainsMonoFamily()
        else -> spaceGroteskFamily()
    },
    fontSize = size,
    // JetBrains Mono is only included in Medium
    fontWeight = if (monospace && NightColors.palette.brandFonts) FontWeight.Medium else weight,
    color = color,
    letterSpacing = letterSpacing,
    lineHeight = lineHeight,
)
