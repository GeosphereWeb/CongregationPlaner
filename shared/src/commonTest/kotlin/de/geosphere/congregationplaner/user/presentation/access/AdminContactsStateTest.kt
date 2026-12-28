package de.geosphere.congregationplaner.user.presentation.access

import de.geosphere.congregationplaner.user.domain.model.AdminContact
import kotlin.test.Test
import kotlin.test.assertEquals

class AdminContactsStateTest {
    @Test
    fun `contact shows first and last name`() {
        assertEquals("Anna Admin", AdminContact("a", "Anna", "Admin").displayName("unknown"))
    }

    @Test
    fun `contact without a name says so`() {
        assertEquals("unknown", AdminContact("a", "", " ").displayName("unknown"))
    }
}
