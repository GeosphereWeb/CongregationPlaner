@file:Suppress("MagicNumber")

package de.geosphere.congregationplaner.ui.nav

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ic_cp_arena_duo
import congregationplaner.uilib.generated.resources.ic_cp_assembly_hall_duo
import congregationplaner.uilib.generated.resources.ic_cp_speaker_audience_duo
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.StatusChip
import de.geosphere.congregationplaner.ui.chip.StatusTone
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val CARD_SHAPE = RoundedCornerShape(8.dp)
private val NESTED_CARD_SHAPE = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
private val ITEM_SHAPE = RoundedCornerShape(10.dp)
private val EDGE_WIDTH = 2.dp
private val TITLE_ICON_SIZE = 24.dp
private val TITLE_ICON_GAP = 4.dp

// The badges sit at the card's right edge above the chevron column (chevron 16 dp + row gap 10 dp - 4 dp inset).
private val BADGE_SHIFT = 22.dp

/**
 * Gruppen-Überschrift einer Liste; [tone] färbt sie, ohne Angabe ist sie gedämpft. [icon] steht in derselben Farbe vor
 * dem Text; bei Duotone-Icons bleibt die halbtransparente Fläche dabei heller.
 */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    tone: StatusTone? = null,
    style: TextStyle = MaterialTheme.typography.labelSmall,
    icon: DrawableResource? = null,
    iconSize: Dp = 16.dp,
) {
    val color = tone?.content ?: NightColors.OnBackgroundMuted
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(iconSize), tint = color)
        Text(text = text.uppercase(), style = style, color = color)
    }
}

/** Größere Überschrift eines Abschnitts mit Icon, für Home und die Gruppen der Versammlung (Figma-Entwurf CP-230). */
@Composable
fun SectionHeading(text: String, icon: DrawableResource, modifier: Modifier = Modifier, tone: StatusTone? = null) =
    SectionLabel(
        text,
        modifier,
        tone,
        MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
        icon,
        iconSize = 20.dp,
    )

/**
 * Karte der Übersicht auf dem Handy. [nested] rückt sie ein und setzt links eine Kante in [accent]; [badge] ist eine
 * kurze Marke wie „1 offen“, [secondBadge] eine zweite darunter; beide stehen oben rechts neben dem Titel, damit der
 * Untertext die ganze Breite hat. [bodyText] steht etwas größer zwischen Titel und Untertext. [supportingTone] färbt den
 * Untertext; [indicator] setzt einen Statuspunkt vor den Titel, [titleIcon] ein Icon direkt vor den Titeltext.
 */
@Composable
@Suppress("LongParameterList")
fun NavCardRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bodyText: String? = null,
    supportingText: String? = null,
    supportingTone: StatusTone? = null,
    selected: Boolean = false,
    nested: Boolean = false,
    accent: Color = NightColors.Border,
    badge: String? = null,
    badgeTone: StatusTone = StatusTone.Gold,
    secondBadge: String? = null,
    secondBadgeTone: StatusTone = StatusTone.Mint,
    indicator: StatusTone? = null,
    titleIcon: DrawableResource? = null,
) {
    val shape = if (nested) NESTED_CARD_SHAPE else CARD_SHAPE
    Row(
        modifier = modifier.padding(start = if (nested) 14.dp else 0.dp)
            .fillMaxWidth()
            // 48 dp bleiben als Mindesthöhe für die Berührungsfläche.
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) NightColors.SurfaceActive else NightColors.Surface)
            .border(1.dp, if (selected) NightColors.Lavender else NightColors.Border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind { if (nested) drawRect(accent, size = Size(EDGE_WIDTH.toPx(), size.height)) }
            .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (indicator != null) Box(Modifier.size(8.dp).background(indicator.content, CircleShape))
        // Der Textblock hat rundum 4 dp Luft; mit dem Kartenrand ergibt das 8/16/8 wie in der Design-Leinwand.
        Column(Modifier.weight(1f).padding(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(TITLE_ICON_GAP)) {
                    if (titleIcon != null) {
                        Icon(
                            painterResource(titleIcon),
                            contentDescription = null,
                            modifier = Modifier.size(TITLE_ICON_SIZE).align(Alignment.CenterVertically),
                            tint = NightColors.OnBackground,
                        )
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, color = NightColors.OnBackground)
                }
                if (badge != null || secondBadge != null) {
                    Column(
                        Modifier.offset(x = BADGE_SHIFT),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (badge != null) StatusChip(badge, badgeTone)
                        if (secondBadge != null) StatusChip(secondBadge, secondBadgeTone)
                    }
                }
            }
            // With a title icon the lines below start under the title text, not under the icon.
            val indent = Modifier.padding(start = if (titleIcon != null) TITLE_ICON_SIZE + TITLE_ICON_GAP else 0.dp)
            if (bodyText != null) {
                Text(
                    bodyText,
                    indent,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NightColors.OnBackgroundBody,
                )
            }
            if (supportingText != null) {
                Text(
                    supportingText,
                    indent,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingTone?.content ?: NightColors.OnBackgroundMuted,
                )
            }
        }
        Chevron()
    }
}

/** Eintrag der festen zweiten Spalte auf Tablet und Desktop; [nested] rückt ihn mit einer feinen Linie ein. */
@Composable
fun NavColumnItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    nested: Boolean = false,
) {
    Row(
        modifier = modifier.padding(start = if (nested) 12.dp else 0.dp)
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(ITEM_SHAPE)
            .background(if (selected) NightColors.HeaderBottom else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .drawBehind {
                if (nested) drawRect(NightColors.Border, size = Size(EDGE_WIDTH.toPx(), size.height))
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) NightColors.OnBackground else NightColors.OnBackgroundBody,
            modifier = Modifier.padding(start = if (nested) 8.dp else 0.dp),
        )
    }
}

@Composable
private fun Chevron() {
    Canvas(Modifier.size(16.dp)) {
        val color = NightColors.OnBackgroundMuted
        val width = 2.dp.toPx()
        val top = Offset(size.width * 0.38f, size.height * 0.25f)
        val tip = Offset(size.width * 0.68f, size.height / 2)
        val bottom = Offset(size.width * 0.38f, size.height * 0.75f)
        drawLine(color, top, tip, width, StrokeCap.Round)
        drawLine(color, tip, bottom, width, StrokeCap.Round)
    }
}

@ThemePreviews
@Composable
private fun NavCardRowPreview() = NightPreviewWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Verwaltung", tone = StatusTone.Gold, icon = Res.drawable.ic_cp_assembly_hall_duo)
        NavCardRow("Allgemeine Versammlungsdaten", {}, supportingText = "Name, Zusammenkunftszeiten")
        NavCardRow(
            "Userverwaltung",
            {},
            supportingText = "Mitglieder, Rollen, Freigaben",
            nested = true,
            accent = NightColors.Gold,
            badge = "1 offen",
            secondBadge = "neu",
        )
        SectionLabel("Planung", icon = Res.drawable.ic_cp_speaker_audience_duo)
        SectionLabel("Ohne Icon")
        SectionHeading("Größere Überschrift", Res.drawable.ic_cp_assembly_hall_duo, tone = StatusTone.Gold)
        NavCardRow("Kreiskongress", {}, supportingText = "Sa, 14. März", titleIcon = Res.drawable.ic_cp_arena_duo)
        NavCardRow("Planung unter der Woche", {}, supportingText = "Aufgabenplaner", supportingTone = StatusTone.Sky)
        NavCardRow(
            "Vortragsplanung",
            {},
            supportingText = "Vortragsplaner · Wochenende, Redner, Historie",
            supportingTone = StatusTone.Mint,
            selected = true,
        )
    }
}

@ThemePreviews
@Composable
private fun NavColumnItemPreview() = NightPreviewWrapper {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        NavColumnItem("Planung unter der Woche", {})
        NavColumnItem("Planung am Wochenende", {}, selected = true, nested = true)
        NavColumnItem("Externe Redner", {}, nested = true)
    }
}
