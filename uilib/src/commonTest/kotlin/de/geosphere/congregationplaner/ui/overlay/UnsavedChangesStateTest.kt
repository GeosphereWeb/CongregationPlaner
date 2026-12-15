package de.geosphere.congregationplaner.ui.overlay

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class UnsavedChangesStateTest {
    private val state = UnsavedChangesState()
    private val left = mutableListOf<String>()
    private var saved = 0

    private fun form(dirty: Boolean) = state.register().apply {
        changes = FormChanges(isDirty = dirty, canSave = true, onSave = { saved++ })
    }

    @Test
    fun leavesAtOnceWithoutChanges() {
        form(dirty = false)
        state.leave { left += "away" }

        assertEquals(listOf("away"), left)
        assertNull(state.pending)
    }

    @Test
    fun asksFirstWithUnsavedChanges() {
        form(dirty = true)
        state.leave { left += "away" }

        assertEquals(emptyList(), left)
        assertNotNull(state.pending)
    }

    @Test
    fun discardLeaves() {
        form(dirty = true)
        state.leave { left += "away" }
        state.discard()

        assertEquals(listOf("away"), left)
        assertNull(state.pending)
    }

    @Test
    fun saveSavesAndStays() {
        form(dirty = true)
        state.leave { left += "away" }
        state.save()

        assertEquals(1, saved)
        assertEquals(emptyList(), left)
        assertNull(state.pending)
    }

    @Test
    fun keepEditingStays() {
        form(dirty = true)
        state.leave { left += "away" }
        state.keepEditing()

        assertEquals(emptyList(), left)
        assertEquals(0, saved)
        assertNull(state.pending)
    }

    @Test
    fun closingAPageOnlyLooksAtThatPage() {
        form(dirty = true)
        val page = form(dirty = false)
        state.leave(page) { left += "page closed" }

        assertEquals(listOf("page closed"), left)
    }

    @Test
    fun anUnregisteredFormNoLongerBlocks() {
        val editor = form(dirty = true)
        state.leave { left += "away" }
        state.unregister(editor)

        assertNull(state.pending)
        state.leave { left += "away" }
        assertEquals(listOf("away"), left)
    }
}
