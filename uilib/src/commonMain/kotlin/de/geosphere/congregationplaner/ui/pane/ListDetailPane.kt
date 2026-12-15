package de.geosphere.congregationplaner.ui.pane

import de.geosphere.congregationplaner.ui.overlay.rememberLeave
import de.geosphere.congregationplaner.ui.appbar.NightTopBar
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.ui.icon.arrowBackIcon
import de.geosphere.congregationplaner.ui.icon.todayIcon
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.ui.button.SecondaryButton

private val WIDE_PADDING = PaddingValues(horizontal = 32.dp, vertical = 28.dp)

/** Der Rand, den jede Pflegeseite (`padding(16.dp)`) um Kopf und Liste/Detail legt. */
private val PAGE_PADDING = 16.dp

/**
 * Lässt den Inhalt [end] und [bottom] über den Rand des Elternelements hinausragen, ohne dessen Größe zu ändern.
 * So reicht der Detailbereich bis an den Fensterrand, obwohl die Seite einen Rand um alles legt.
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
 * Detailbereich einer Listen-/Detailansicht. Auf großen Fenstern (Liste sichtbar) liegt er auf `SurfaceDetail` mit
 * 28 × 32 dp Innenabstand und ragt rechts und unten über den Seitenrand bis an den Fensterrand. Auf dem Handy
 * ([showBack]) verdeckt er die Liste und erscheint wie eine Seite: oben [title] mit Zurück-Pfeil. [bottomBar] (z. B.
 * Speichern) steht fest unten im Daumenbereich, der Inhalt darüber scrollt.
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
                backDescription = "Zurück zur Liste",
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

/** Ruhiger Hinweis mittig im Detailbereich, solange nichts ausgewählt ist. */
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
 * Kopf einer Liste: Titel, optional ein Untertitel und – wenn [onPrevious] bzw. [onNext] gesetzt sind – zwei
 * Pfeile zum Blättern (z. B. Jahr zurück/vor), je 44 dp groß; [pageLabel] steht zwischen den Pfeilen (z. B. das Jahr),
 * darunter [onToday] als Kalender-Icon „Heute“.
 */
@Composable
@Suppress("LongParameterList")
fun ListPaneHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onPrevious: (() -> Unit)? = null,
    previousDescription: String = "Zurück",
    onNext: (() -> Unit)? = null,
    nextDescription: String = "Vor",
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
                        // Der Pfeil nach rechts ist der gespiegelte Zurück-Pfeil.
                        Icon(arrowBackIcon, nextDescription, Modifier.scale(scaleX = -1f, scaleY = 1f))
                    }
                }
                if (onToday != null) {
                    Spacer(Modifier.weight(1f))
                    FilledTonalIconButton(onClick = onToday, modifier = Modifier.size(44.dp)) {
                        Icon(todayIcon, contentDescription = "Heute")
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
