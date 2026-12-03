package de.geosphere.congregationplaner.ui.list

/**
 * Die Stelle, an der ein gezogener Eintrag landet: Er rückt an einem Nachbarn vorbei, sobald seine vordere Kante (beim
 * Ziehen nach unten die untere, nach oben die obere) die Mitte des Nachbarn erreicht. [heights] sind die Höhen in der
 * ursprünglichen Reihenfolge, [dragOffset] der Ziehweg; das Ergebnis liegt immer in [heights].indices.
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

/** Versatz eines nicht gezogenen Eintrags, der für den gezogenen ([from] → [target]) Platz macht. */
internal fun displacement(index: Int, from: Int, target: Int, draggedHeight: Float, spacing: Float): Float = when {
    index == from -> 0f
    from < target && index in (from + 1)..target -> -(draggedHeight + spacing)
    target < from && index in target until from -> draggedHeight + spacing
    else -> 0f
}

/**
 * Wie weit pro Bild gescrollt wird, während der Finger bei [pointerY] im sichtbaren Bereich [visibleTop]..[visibleBottom]
 * steht: in der Randzone [edge] linear bis [maxStep] (oben negativ, unten positiv), sonst 0. Eine Randzone gilt nur, wo
 * die Spalte abgeschnitten ist ([cutTop], [cutBottom]); liegt ihr Ende sichtbar, gibt es dort nichts zu scrollen.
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
