package de.geosphere.congregationplaner.ui.list

/**
 * Where a released entry snaps: [Closed] is flush, [Start] shows the actions at the start (swipe right), [End] those at
 * the end (swipe left).
 */
enum class SwipeAnchor { Closed, Start, End }

/** The offset of the entry in pixels: positive reveals the actions at the start, negative those at the end. */
internal fun anchorOffset(anchor: SwipeAnchor, startWidth: Float, endWidth: Float): Float = when (anchor) {
    SwipeAnchor.Closed -> 0f
    SwipeAnchor.Start -> startWidth
    SwipeAnchor.End -> -endWidth
}

/** Limits the offset to the area the actions reveal; without actions on a side it stays at 0. */
internal fun clampOffset(offset: Float, startWidth: Float, endWidth: Float): Float =
    offset.coerceIn(if (endWidth > 0f) -endWidth else 0f, startWidth.coerceAtLeast(0f))

/** Snaps as soon as at least half the action width is revealed; otherwise the entry springs back. */
internal fun settleAnchor(offset: Float, startWidth: Float, endWidth: Float): SwipeAnchor = when {
    startWidth > 0f && offset >= startWidth / 2f -> SwipeAnchor.Start
    endWidth > 0f && offset <= -endWidth / 2f -> SwipeAnchor.End
    else -> SwipeAnchor.Closed
}
