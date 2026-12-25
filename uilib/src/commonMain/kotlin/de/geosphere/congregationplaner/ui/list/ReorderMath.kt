package de.geosphere.congregationplaner.ui.list

/**
 * The position where a dragged entry lands: it moves past a neighbour as soon as its leading edge (when dragging down
 * the bottom one, up the top one) reaches the middle of the neighbour. [heights] are the heights in the original order,
 * [dragOffset] the drag distance; the result is always in [heights].indices.
 */
internal fun reorderTarget(from: Int, dragOffset: Float, heights: List<Float>, spacing: Float): Int {
    if (from !in heights.indices) return from
    val tops = heights.runningFold(0f) { top, height -> top + height + spacing }
    fun center(i: Int) = tops[i] + heights[i] / 2f
    var target = from
    if (dragOffset > 0f) {
        val bottom = tops[from] + heights[from] + dragOffset
        while (target < heights.lastIndex && bottom >= center(target + 1)) target++
    } else if (dragOffset < 0f) {
        val top = tops[from] + dragOffset
        while (target > 0 && top <= center(target - 1)) target--
    }
    return target
}

/** Offset of a non-dragged entry that makes room for the dragged one ([from] → [target]). */
internal fun displacement(index: Int, from: Int, target: Int, draggedHeight: Float, spacing: Float): Float = when {
    index == from -> 0f
    from < target && index in (from + 1)..target -> -(draggedHeight + spacing)
    target < from && index in target until from -> draggedHeight + spacing
    else -> 0f
}

/**
 * How far to scroll per frame while the finger is at [pointerY] in the visible area [visibleTop]..[visibleBottom]:
 * in the edge zone [edge] linear up to [maxStep] (negative at the top, positive at the bottom), otherwise 0. An edge
 * zone applies only where the column is cut off ([cutTop], [cutBottom]); if its end is visible there is nothing to
 * scroll.
 */
@Suppress("LongParameterList")
internal fun autoScrollDelta(
    pointerY: Float,
    visibleTop: Float,
    visibleBottom: Float,
    edge: Float,
    maxStep: Float,
    cutTop: Boolean = true,
    cutBottom: Boolean = true,
): Float = when {
    cutTop && pointerY < visibleTop + edge -> -maxStep * ((visibleTop + edge - pointerY) / edge).coerceAtMost(1f)
    cutBottom && pointerY > visibleBottom - edge ->
        maxStep * ((pointerY - (visibleBottom - edge)) / edge).coerceAtMost(1f)
    else -> 0f
}
