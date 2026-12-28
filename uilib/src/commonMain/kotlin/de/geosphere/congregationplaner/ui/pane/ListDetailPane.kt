package de.geosphere.congregationplaner.ui.pane

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ui_back
import congregationplaner.uilib.generated.resources.ui_forward
import congregationplaner.uilib.generated.resources.ui_back_to_list
import congregationplaner.uilib.generated.resources.ui_today
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.ui.appbar.NightTopBar
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.icon.arrowBackIcon
import de.geosphere.congregationplaner.ui.icon.todayIcon
import de.geosphere.congregationplaner.ui.overlay.rememberLeave
import org.jetbrains.compose.resources.stringResource

private val WIDE_PADDING = PaddingValues(horizontal = 32.dp, vertical = 28.dp)

/** The margin every maintenance page (`padding(16.dp)`) puts around header and list/detail. */
private val PAGE_PADDING = 16.dp

/**
 * Lets the content reach beyond the edge of the parent by [end] and [bottom] without changing its size. So the detail
 * area reaches the window edge although the page puts a margin around everything.
 */
private fun Modifier.bleed(end: Dp, bottom: Dp): Modifier = layout { measurable, constraints ->
    val extraWidth = if (constraints.hasBoundedWidth) end.roundToPx() else 0
    val extraHeight = if (constraints.hasBoundedHeight) bottom.roundToPx() else 0
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minWidth + extraWidth,
            maxWidth = constraints.maxWidth + extraWidth,
            minHeight = constraints.minHeight + extraHeight,
            maxHeight = constraints.maxHeight + extraHeight,
        ),
    )
    val width = constraints.constrainWidth(placeable.width - extraWidth)
    val height = constraints.constrainHeight(placeable.height - extraHeight)
    layout(width, height) { placeable.place(0, 0) }
}

/**
 * Detail area of a list/detail view. On large windows (list visible) it lies on `SurfaceDetail` with 28 × 32 dp inner
 * padding and reaches beyond the page margin on the right and bottom to the window edge. On the phone ([showBack]) it
 * covers the list and appears like a page: [title] with back arrow at the top. [bottomBar] (e.g. save) is fixed at the
 * bottom within thumb reach, the content above scrolls.
 */
@Composable
@Suppress("LongParameterList")
fun DetailPane(
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backEnabled: Boolean = true,
    title: String = "",
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .then(if (showBack) Modifier else Modifier.bleed(end = PAGE_PADDING, bottom = PAGE_PADDING))
            .fillMaxSize()
            .then(if (showBack) Modifier else Modifier.background(NightColors.SurfaceDetail)),
    ) {
        if (showBack) {
            val leave = rememberLeave()
            NightTopBar(
                title = title,
                backIcon = arrowBackIcon,
                backDescription = stringResource(Res.string.ui_back_to_list),
                onBack = { if (backEnabled) leave(onBack) },
            )
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(if (showBack) PaddingValues(top = 12.dp) else WIDE_PADDING),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
        if (bottomBar != null) {
            Box(Modifier.fillMaxWidth().padding(if (showBack) PaddingValues(top = 8.dp) else WIDE_PADDING)) {
                bottomBar()
            }
        }
    }
}

/** Quiet hint centred in the detail area while nothing is selected. */
@Composable
fun DetailPlaceholder(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = NightColors.OnBackgroundMuted,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Header of a list: title, optionally a subtitle and – if [onPrevious] or [onNext] are set – two arrows for paging
 * (e.g. year back/forward), each 44 dp; [pageLabel] is between the arrows (e.g. the year), below [onToday] as calendar
 * icon "today".
 */
@Composable
@Suppress("LongParameterList")
fun ListPaneHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onPrevious: (() -> Unit)? = null,
    previousDescription: String = stringResource(Res.string.ui_back),
    onNext: (() -> Unit)? = null,
    nextDescription: String = stringResource(Res.string.ui_forward),
    onToday: (() -> Unit)? = null,
    pageLabel: String? = null,
) {
    // Filled buttons, so arrows and "today" are recognisable as something to press. They sit in their own row below
    // the title, so a long title stays on one line on a phone.
    val hasControls = onPrevious != null || onNext != null || onToday != null || pageLabel != null
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = NightColors.OnBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = NightColors.OnBackgroundMuted)
        }
        if (hasControls) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onPrevious != null) {
                    FilledTonalIconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                        Icon(arrowBackIcon, contentDescription = previousDescription)
                    }
                }
                if (pageLabel != null) {
                    Text(pageLabel, style = MaterialTheme.typography.titleMedium, color = NightColors.OnBackground)
                }
                if (onNext != null) {
                    FilledTonalIconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                        // The arrow to the right is the mirrored back arrow.
                        Icon(arrowBackIcon, nextDescription, Modifier.scale(scaleX = -1f, scaleY = 1f))
                    }
                }
                if (onToday != null) {
                    Spacer(Modifier.weight(1f))
                    FilledTonalIconButton(onClick = onToday, modifier = Modifier.size(44.dp)) {
                        Icon(todayIcon, contentDescription = stringResource(Res.string.ui_today))
                    }
                }
            }
        }
    }
}

@Preview(name = "Handy", widthDp = 360, heightDp = 400)
@Composable
private fun DetailPanePhonePreview() = AppTheme {
    DetailPane(showBack = true, onBack = {}, title = "Termin") { DetailPlaceholder("Wähle einen Termin zum Bearbeiten aus.") }
}

@Preview(name = "Tablet", widthDp = 700, heightDp = 400)
@Composable
private fun DetailPaneWidePreview() = AppTheme {
    Column {
        ListPaneHeader("Planung am Wochenende", onPrevious = {}, onNext = {}, onToday = {}, pageLabel = "2026")
        DetailPane(showBack = false, onBack = {}) { DetailPlaceholder("Wähle einen Termin zum Bearbeiten aus.") }
    }
}
