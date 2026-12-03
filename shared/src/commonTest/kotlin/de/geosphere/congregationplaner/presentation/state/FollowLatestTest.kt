package de.geosphere.congregationplaner.presentation.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FollowLatestTest {
    @Test
    fun `a clean editor follows a changed entry`() {
        assertEquals("neu", followLatest(original = "alt", latest = "neu", keep = false))
    }

    @Test
    fun `own changes or saving or an unchanged or missing entry keep the editor`() {
        assertNull(followLatest(original = "alt", latest = "neu", keep = true))
        assertNull(followLatest(original = "alt", latest = "alt", keep = false))
        assertNull(followLatest(original = "alt", latest = null, keep = false))
    }
}
