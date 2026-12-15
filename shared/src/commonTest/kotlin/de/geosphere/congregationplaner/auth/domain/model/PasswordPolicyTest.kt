package de.geosphere.congregationplaner.auth.domain.model

import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement.LOWERCASE
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement.MAX_LENGTH
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement.MIN_LENGTH
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement.NON_ALPHANUMERIC
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement.NUMERIC
import de.geosphere.congregationplaner.auth.domain.model.PasswordRequirement.UPPERCASE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PasswordPolicyTest {
    @Test
    fun `a password meeting every rule is strong`() {
        val check = PasswordPolicy.check("Abcdef1!xy")
        assertTrue(check.isStrong)
        assertEquals(emptySet(), check.missing)
        assertEquals(0, check.charactersMissing)
    }

    @Test
    fun `a short lowercase password misses length and three character classes`() {
        val check = PasswordPolicy.check("abc")
        assertEquals(setOf(MIN_LENGTH, UPPERCASE, NUMERIC, NON_ALPHANUMERIC), check.missing)
        assertEquals(7, check.charactersMissing)
        assertFalse(check.isStrong)
    }

    @Test
    fun `a plus sign is not a special character`() {
        assertEquals(setOf(NON_ALPHANUMERIC), PasswordPolicy.check("Sonntag+2026").missing)
    }

    @Test
    fun `every listed special character counts`() {
        PasswordPolicy.NON_ALPHANUMERIC.forEach { special ->
            assertTrue(PasswordPolicy.check("Abcdefgh1${special}c").isStrong, "Zeichen $special")
        }
    }

    @Test
    fun `umlauts count as upper and lower case letters`() {
        assertTrue(PasswordPolicy.check("ÄÖÜäöü1234!").isStrong)
    }

    @Test
    fun `a password longer than the maximum misses the maximum length`() {
        assertEquals(setOf(MAX_LENGTH), PasswordPolicy.check("A".repeat(4096) + "b1!").missing)
    }

    @Test
    fun `an empty password misses everything and all ten characters`() {
        val check = PasswordPolicy.check("")
        assertEquals(setOf(MIN_LENGTH, LOWERCASE, UPPERCASE, NUMERIC, NON_ALPHANUMERIC), check.missing)
        assertEquals(10, check.charactersMissing)
    }
}
