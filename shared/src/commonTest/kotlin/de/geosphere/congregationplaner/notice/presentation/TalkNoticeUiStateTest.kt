package de.geosphere.congregationplaner.notice.presentation

import de.geosphere.congregationplaner.notice.domain.model.TalkNoticeSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkNoticeUiStateTest {
    private val saved = TalkNoticeUiState(settings = TalkNoticeSettings(title = "Öffentliche Vorträge"))

    @Test
    fun `the saved title has no unsaved changes`() {
        assertFalse(saved.copy(titleDraft = "Öffentliche Vorträge").isTitleDirty)
    }

    @Test
    fun `a typed title differing from the saved one is unsaved`() {
        assertTrue(saved.copy(titleDraft = "Vorträge").isTitleDirty)
    }
}
