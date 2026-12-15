package de.geosphere.congregationplaner.talk.presentation.common

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkPauseEditorTest {
    private val opened = TalkPauseEditor(12, from = LocalDate(2027, 3, 1), to = null)

    @Test
    fun `a freshly opened pause has no unsaved changes`() {
        assertFalse(opened.isDirty)
    }

    @Test
    fun `changing a date is an unsaved change`() {
        assertTrue(opened.copy(to = LocalDate(2027, 5, 31)).isDirty)
        assertTrue(opened.copy(from = null).isDirty)
    }

    @Test
    fun `changing a date back is no change`() {
        assertFalse(opened.copy(to = LocalDate(2027, 5, 31)).copy(to = null).isDirty)
    }
}
