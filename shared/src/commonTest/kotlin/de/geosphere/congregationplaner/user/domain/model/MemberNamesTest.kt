package de.geosphere.congregationplaner.user.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MemberNamesTest {
    private fun member(lastName: String, firstName: String) =
        AppUser(uid = "$lastName-$firstName", profile = MemberProfile(lastName = lastName, firstName = firstName))

    @Test
    fun `lists show the last name first`() {
        assertEquals("Muster Max", member("Muster", "Max").listName)
        assertEquals("Muster", member("Muster", "").listName)
        assertEquals("Max", member("", "Max").listName)
    }

    @Test
    fun `without a name lists show the login name or the address`() {
        assertEquals("Max Muster", AppUser(uid = "1", displayName = "Max Muster").listName)
        assertEquals("neu@example.com", AppUser(uid = "1", email = "neu@example.com").listName)
    }

    @Test
    fun `members are sorted by last name and then by first name`() {
        val sorted = listOf(
            member("Berg", "Tim"),
            member("Bergmann", "Anna"),
            member("berg", "Lea"),
            member("Alt", "Zoe"),
        ).sortedWith(memberNameOrder)

        assertEquals(listOf("Alt Zoe", "berg Lea", "Berg Tim", "Bergmann Anna"), sorted.map { it.listName })
    }

    @Test
    fun `umlauts are sorted like their base letters`() {
        val sorted = listOf(
            member("Zander", "Max"),
            member("Özdemir", "Ali"),
            member("Otto", "Eva"),
            member("Weiß", "Ute"),
            member("Weiss", "Ulf"),
        ).sortedWith(memberNameOrder)

        assertEquals(listOf("Otto", "Özdemir", "Weiss", "Weiß", "Zander"), sorted.map { it.profile.lastName })
    }
}
