package de.geosphere.congregationplaner.ui.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ui_move_down
import congregationplaner.uilib.generated.resources.ui_move_up
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.icon.dragHandleIcon
import org.jetbrains.compose.resources.stringResource

/**
 * A non-scrolling column whose [count] entries can be reordered by dragging at the handle: the dragged entry follows
 * the
 * finger, the others move aside animated; at the edge of the visible area [scrollState] (the page containing the
 * column)
 * scrolls along. [onMove] arrives on release, only if the position changes. [item] gets the modifier for its handle;
 * the
 * handle offers accessibility actions "up"/"down".
 */
@Composable
fun ReorderableColumn(
    count: Int,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    enabled: Boolean = true,
    spacing: Dp = 12.dp,
    item: @Composable (index: Int, handle: Modifier, isDragging: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val spacingPx = with(density) { spacing.toPx() }
    val edgePx = with(density) { AUTO_SCROLL_EDGE.toPx() }
    val maxStepPx = with(density) { AUTO_SCROLL_STEP.toPx() }
    val heights = remember { mutableStateListOf<Float>() }
    while (heights.size < count) heights.add(0f)
    var visible by remember { mutableStateOf(Rect.Zero) }
    var cut by remember { mutableStateOf(false to false) }
    val drag = remember { DragState() }
    val currentOnMove by rememberUpdatedState(onMove)
    val currentCount by rememberUpdatedState(count)

    val from = drag.index
    val target = from?.let { reorderTarget(it, drag.offset, heights.take(count), spacingPx) }

    // If the handle of the dragged entry disappears (locked, entry removed), the drag ends.
    LaunchedEffect(enabled, count) {
        if (!enabled || (drag.index ?: -1) >= count) drag.reset()
    }

    LaunchedEffect(from, scrollState) {
        if (from == null || scrollState == null) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val delta =
                autoScrollDelta(drag.pointerY, visible.top, visible.bottom, edgePx, maxStepPx, cut.first, cut.second)
            if (delta != 0f) {
                val consumed = scrollState.scrollBy(delta)
                drag.scrolled += consumed
                drag.offset += consumed
            }
        }
    }

    Column(
        modifier.onGloballyPositioned {
            visible = it.boundsInRoot()
            val top = it.positionInRoot().y
            cut = (visible.top > top) to (visible.bottom < top + it.size.height)
        },
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        repeat(count) { index ->
            val shift by animateFloatAsState(
                if (from == null || target == null) {
                    0f
                } else {
                    displacement(index, from, target, heights.getOrElse(from) { 0f }, spacingPx)
                },
            )
            val isDragging = index == from
            val moveUp = stringResource(Res.string.ui_move_up)
            val moveDown = stringResource(Res.string.ui_move_down)
            val handle = if (enabled) {
                Modifier
                    .handleCoordinates(drag, index)
                    .pointerInput(index) {
                        try {
                            detectDragGestures(
                                onDragStart = { start -> drag.start(index, start) },
                                onDrag = { change, _ -> drag.moveTo(change.position) },
                                onDragEnd = {
                                    val origin = drag.index
                                    val moved = origin?.let {
                                        reorderTarget(it, drag.offset, heights.take(currentCount), spacingPx)
                                    }
                                    drag.reset()
                                    if (origin != null && moved != null && moved != origin) currentOnMove(origin, moved)
                                },
                                onDragCancel = { drag.reset() },
                            )
                        } finally {
                            if (drag.index == index) drag.reset()
                        }
                    }
                    .semantics {
                        customActions = buildList {
                            if (index > 0) add(moveAction(moveUp) { currentOnMove(index, index - 1) })
                            if (index < count - 1) add(moveAction(moveDown) { currentOnMove(index, index + 1) })
                        }
                    }
            } else {
                Modifier
            }
            Box(
                Modifier
                    .onSizeChanged { if (index < heights.size) heights[index] = it.height.toFloat() }
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer {
                        // Without dragging everything is in its place; so nothing jumps back after reordering.
                        translationY = when {
                            from == null -> 0f
                            isDragging -> drag.offset
                            else -> shift
                        }
                        shadowElevation = if (isDragging) DRAG_ELEVATION * density.density else 0f
                    }
                    .then(if (isDragging) Modifier.scale(DRAG_SCALE) else Modifier),
            ) {
                item(index, handle, isDragging)
            }
        }
    }
}

/** The state of a running drag; finger positions in root coordinates so that moving along does not disturb. */
private class DragState {
    var index by mutableStateOf<Int?>(null)
    var offset by mutableFloatStateOf(0f)
    var pointerY by mutableFloatStateOf(0f)
    var scrolled = 0f
    val handles = mutableMapOf<Int, LayoutCoordinates>()
    private var startY = 0f

    fun start(index: Int, local: Offset) {
        val y = rootY(index, local) ?: return
        this.index = index
        startY = y
        pointerY = y
        scrolled = 0f
        offset = 0f
    }

    fun moveTo(local: Offset) {
        val current = index ?: return
        pointerY = rootY(current, local) ?: return
        offset = pointerY - startY + scrolled
    }

    fun reset() {
        index = null
        offset = 0f
        scrolled = 0f
    }

    private fun rootY(index: Int, local: Offset): Float? =
        handles[index]?.takeIf { it.isAttached }?.localToRoot(local)?.y
}

private fun moveAction(label: String, move: () -> Unit) = CustomAccessibilityAction(label) {
    move()
    true
}

private fun Modifier.handleCoordinates(drag: DragState, index: Int) =
    onGloballyPositioned { drag.handles[index] = it }

private val AUTO_SCROLL_EDGE = 56.dp
private val AUTO_SCROLL_STEP = 12.dp
private const val DRAG_ELEVATION = 8f
private const val DRAG_SCALE = 1.02f

@ThemePreviews
@Composable
private fun ReorderableColumnPreview() = PreviewThemeWrapper {
    ReorderableColumn(count = 3, onMove = { _, _ -> }, modifier = Modifier.padding(16.dp)) { index, handle, _ ->
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(dragHandleIcon, contentDescription = "Verschieben", modifier = handle)
                Text("Eintrag ${index + 1}", Modifier.padding(start = 8.dp))
            }
        }
    }
}
