package de.geosphere.congregationplaner.presentation.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListDetailNavigationTest {
    @Test
    fun `back closes an open detail on a small screen`() {
        assertTrue(closesDetailOnBack(singlePane = true, hasDetail = true))
    }

    @Test
    fun `back leaves the area when no detail is open`() {
        assertFalse(closesDetailOnBack(singlePane = true, hasDetail = false))
    }

    @Test
    fun `back leaves the area on a wide screen where list and detail stand side by side`() {
        assertFalse(closesDetailOnBack(singlePane = false, hasDetail = true))
    }
}
