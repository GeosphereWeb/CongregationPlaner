package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkScheduleSlotsUpdateTest {
    private val open = TalkSlot(LocalDate(2026, 12, 6), LocalTime(17, 30), note = "alt")
    private val changedElsewhere = open.copy(note = "neu")
    private val state = TalkScheduleUiState(year = 2026, isLoading = true, editor = TalkSlotEditorState(open, open))

    @Test
    fun `an unchanged open editor shows the new state of its slot`() {
        val updated = state.withSlots(listOf(changedElsewhere))

        assertEquals(TalkSlotEditorState(changedElsewhere, changedElsewhere), updated.editor)
        assertEquals(listOf(changedElsewhere), updated.slots)
        assertEquals(false, updated.isLoading)
    }

    @Test
    fun `own unsaved input is kept`() {
        val typing = state.copy(editor = TalkSlotEditorState(open.copy(note = "meins"), open))

        assertEquals(typing.editor, typing.withSlots(listOf(changedElsewhere)).editor)
    }

    @Test
    fun `while saving and for a new slot the editor stays as it is`() {
        val saving = state.copy(isSaving = true)
        val newSlot = state.copy(editor = TalkSlotEditorState(open))

        assertEquals(saving.editor, saving.withSlots(listOf(changedElsewhere)).editor)
        assertEquals(newSlot.editor, newSlot.withSlots(listOf(changedElsewhere)).editor)
    }

    @Test
    fun `a slot that is gone keeps the editor open as it is`() {
        assertEquals(state.editor, state.withSlots(emptyList()).editor)
    }
}
