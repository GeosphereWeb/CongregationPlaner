package de.geosphere.congregationplaner.ui.overlay

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OverlayHostStateTest {
    private val host = OverlayHostState()

    @Test
    fun `entries keep the order of opening`() {
        host.open(OverlayKind.PAGE)
        host.open(OverlayKind.BAR)

        assertEquals(listOf(OverlayKind.PAGE, OverlayKind.BAR), host.entries.map { it.kind })
    }

    @Test
    fun `close keeps the entry until it is removed`() {
        val entry = host.open(OverlayKind.PAGE)

        host.close(entry.id)
        assertFalse(entry.visible)
        assertEquals(1, host.entries.size)

        host.remove(entry.id)
        assertTrue(host.entries.isEmpty())
    }

    @Test
    fun `back on an enabled entry dismisses it`() {
        var dismissed = 0
        val entry = host.open(OverlayKind.PAGE).apply { onDismiss = { dismissed++ } }

        assertTrue(host.back(entry.id))
        assertEquals(1, dismissed)
    }

    @Test
    fun `back on a locked entry is consumed without closing`() {
        var dismissed = 0
        val entry = host.open(OverlayKind.BAR).apply {
            onDismiss = { dismissed++ }
            enabled = false
        }

        assertTrue(host.back(entry.id))
        assertEquals(0, dismissed)
    }

    @Test
    fun `updating an open entry keeps its position and id`() {
        val first = host.open(OverlayKind.PAGE)
        val second = host.open(OverlayKind.PAGE)
        val firstId = first.id

        first.onDismiss = {}

        assertEquals(listOf(first, second), host.entries)
        assertEquals(firstId, host.entries.first().id)
    }

    @Test
    fun `a removed entry is gone after its exit`() {
        val entry = host.open(OverlayKind.PAGE)

        host.close(entry.id)
        host.remove(entry.id)

        assertTrue(host.entries.isEmpty())
        assertFalse(host.back(entry.id))
    }

    @Test
    fun `back on a closing entry does not dismiss again`() {
        var dismissed = 0
        val entry = host.open(OverlayKind.BAR).apply { onDismiss = { dismissed++ } }

        host.close(entry.id)

        assertTrue(host.back(entry.id))
        assertEquals(0, dismissed)
    }

    @Test
    fun `a closing entry accepts no input`() {
        val entry = host.open(OverlayKind.BAR)
        assertTrue(entry.acceptsInput)

        host.close(entry.id)

        assertFalse(entry.acceptsInput)
    }
}
