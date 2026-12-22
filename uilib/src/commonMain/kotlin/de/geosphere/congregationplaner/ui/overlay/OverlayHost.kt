package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/** Ab dieser Breite ist eine Seite eine Spalte rechts statt des ganzen Fensters (wie `WIDTH_DP_MEDIUM_LOWER_BOUND`). */
private val WIDE_BREAKPOINT = 600.dp
private val PAGE_WIDTH = 420.dp
private val BAR_MAX_WIDTH = 560.dp
private const val SCRIM_ALPHA = 0.5f

/** Der Host der App; `null` in Previews, dort zeichnen Seiten und Leisten an Ort und Stelle. */
val LocalOverlayHost: ProvidableCompositionLocal<OverlayHostState?> = staticCompositionLocalOf { null }

/**
 * Zeichnet [content] und darüber alle offenen Seiten und Leisten in der Reihenfolge des Öffnens. Liegt an der Wurzel
 * der App, damit eine Seite nie nur in einer Spalte oder einem Pane landet. Hier schließt sich auch die Tastatur, wenn
 * man daneben tippt, per Touch scrollt oder „Fertig“ drückt.
 */
@Composable
fun OverlayHost(content: @Composable () -> Unit) {
    val state = remember { OverlayHostState() }
    val unsavedChanges = remember { UnsavedChangesState() }
    CompositionLocalProvider(LocalOverlayHost provides state, LocalUnsavedChanges provides unsavedChanges) {
        ClearFocusOnKeyboardHide {
            BoxWithConstraints(Modifier.fillMaxSize().clearFocusOnTapOrScroll()) {
                content()
                UnsavedChangesPrompt(unsavedChanges)
                val wide = maxWidth >= WIDE_BREAKPOINT
                state.entries.forEach { entry ->
                    key(entry.id) { OverlayLayer(entry, wide, state) }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.OverlayLayer(entry: OverlayEntry, wide: Boolean, state: OverlayHostState) {
    val transition = remember { MutableTransitionState(false) }
    transition.targetState = entry.visible
    LaunchedEffect(transition.isIdle, transition.currentState) {
        if (transition.isIdle && !transition.currentState) state.remove(entry.id)
    }
    // Auf dem Handy deckt die Seite alles ab; daneben tippen gibt es dort nicht.
    val scrimCloses = entry.kind == OverlayKind.BAR || wide
    AnimatedVisibility(transition, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = SCRIM_ALPHA)).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { if (scrimCloses) state.back(entry.id) },
        )
    }
    when (entry.kind) {
        OverlayKind.PAGE -> AnimatedVisibility(
            visibleState = transition,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                .then(if (wide) Modifier.width(PAGE_WIDTH) else Modifier.fillMaxWidth()),
        ) { OverlayContent(entry) }

        OverlayKind.BAR -> AnimatedVisibility(
            visibleState = transition,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
                .then(if (wide) Modifier.widthIn(max = BAR_MAX_WIDTH) else Modifier.fillMaxWidth()),
        ) { OverlayContent(entry) }
    }
}

/** Der Inhalt; während des Hinausfahrens fängt eine Schicht darüber alle Berührungen ab. */
@Composable
private fun OverlayContent(entry: OverlayEntry) {
    Box {
        entry.content()
        if (!entry.acceptsInput) {
            Box(
                Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                },
            )
        }
    }
}

/**
 * Meldet [body] beim Host an, solange die Aufrufstelle in der Komposition ist, und fängt Zurück ab. Ohne Host
 * (Previews) wird [body] an Ort und Stelle gezeichnet.
 */
@Composable
internal fun Overlay(kind: OverlayKind, onDismiss: () -> Unit, enabled: Boolean, body: @Composable () -> Unit) {
    val host = LocalOverlayHost.current
    if (host == null) {
        body()
        return
    }
    var entry by remember { mutableStateOf<OverlayEntry?>(null) }
    DisposableEffect(host) {
        val opened = host.open(kind)
        entry = opened
        onDispose { host.close(opened.id) }
    }
    SideEffect {
        entry?.let {
            it.content = body
            it.onDismiss = onDismiss
            it.enabled = enabled
        }
    }
    // Hier und nicht im Host: Die zuletzt geöffnete Aufrufstelle meldet sich zuletzt an und bekommt Zurück zuerst.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = entry != null,
        onBackCompleted = { entry?.let { host.back(it.id) } },
    )
}
