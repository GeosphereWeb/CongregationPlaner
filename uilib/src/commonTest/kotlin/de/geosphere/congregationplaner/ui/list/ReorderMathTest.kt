package de.geosphere.congregationplaner.ui.list

import kotlin.test.Test
import kotlin.test.assertEquals

class ReorderMathTest {
    private val heights = listOf(100f, 100f, 100f)

    @Test
    fun `small drag keeps the position`() = assertEquals(0, reorderTarget(0, 40f, heights, 10f))

    @Test
    fun `dragging past the neighbours centre moves one down`() = assertEquals(1, reorderTarget(0, 60f, heights, 10f))

    @Test
    fun `dragging up past the neighbours centre moves one up`() = assertEquals(1, reorderTarget(2, -60f, heights, 10f))

    @Test
    fun `dragging beyond the list stays at the last place`() = assertEquals(2, reorderTarget(0, 5000f, heights, 10f))

    @Test
    fun `dragging above the list stays at the first place`() = assertEquals(0, reorderTarget(2, -5000f, heights, 10f))

    @Test
    fun `a tall card passes a short neighbour once its edge crosses the neighbours centre`() {
        val mixed = listOf(300f, 50f)
        assertEquals(0, reorderTarget(0, 20f, mixed, 0f))
        assertEquals(1, reorderTarget(0, 30f, mixed, 0f))
    }

    @Test
    fun `cards between start and target move up by the dragged height`() {
        assertEquals(-110f, displacement(1, from = 0, target = 2, draggedHeight = 100f, spacing = 10f))
        assertEquals(-110f, displacement(2, from = 0, target = 2, draggedHeight = 100f, spacing = 10f))
        assertEquals(0f, displacement(0, from = 1, target = 2, draggedHeight = 100f, spacing = 10f))
    }

    @Test
    fun `cards between target and start move down by the dragged height`() {
        assertEquals(110f, displacement(0, from = 2, target = 0, draggedHeight = 100f, spacing = 10f))
        assertEquals(0f, displacement(2, from = 1, target = 0, draggedHeight = 100f, spacing = 10f))
    }

    @Test
    fun `auto scroll only near the edges`() {
        assertEquals(0f, autoScrollDelta(500f, 0f, 1000f, edge = 100f, maxStep = 20f))
        assertEquals(-20f, autoScrollDelta(0f, 0f, 1000f, edge = 100f, maxStep = 20f))
        assertEquals(10f, autoScrollDelta(950f, 0f, 1000f, edge = 100f, maxStep = 20f))
        assertEquals(20f, autoScrollDelta(1200f, 0f, 1000f, edge = 100f, maxStep = 20f))
    }

    @Test
    fun `no auto scroll at an edge where the column is not cut off`() {
        assertEquals(0f, autoScrollDelta(950f, 0f, 1000f, edge = 100f, maxStep = 20f, cutTop = true, cutBottom = false))
        assertEquals(0f, autoScrollDelta(0f, 0f, 1000f, edge = 100f, maxStep = 20f, cutTop = false, cutBottom = true))
        assertEquals(10f, autoScrollDelta(950f, 0f, 1000f, edge = 100f, maxStep = 20f, cutTop = false, cutBottom = true))
    }
}
