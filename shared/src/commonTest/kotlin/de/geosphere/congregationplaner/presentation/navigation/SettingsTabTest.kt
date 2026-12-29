package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.presentation.navigation.SettingsTab.ABSENCES
import de.geosphere.congregationplaner.presentation.navigation.SettingsTab.EMERGENCY_CONTACTS
import de.geosphere.congregationplaner.presentation.navigation.SettingsTab.GENERAL
import de.geosphere.congregationplaner.presentation.navigation.SettingsTab.MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.presentation.navigation.SettingsTab.PROFILE
import de.geosphere.congregationplaner.presentation.navigation.SettingsTab.SIGN_IN
import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTabTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")

    @Test
    fun `approved members get the absence tab`() {
        val member = AppUser(uid = "u", approved = true, congregation = congregation)

        assertEquals(true, ABSENCES in settingsTabs(member))
        assertEquals(false, ABSENCES in settingsTabs(member.copy(approved = false)))
        assertEquals(false, ABSENCES in settingsTabs(member.copy(isMember = false)))
    }

    @Test
    fun `a member with an account sees all tabs`() {
        assertEquals(
            listOf(PROFILE, EMERGENCY_CONTACTS, MESSAGE_TEMPLATES, SIGN_IN, GENERAL),
            settingsTabs(AppUser(uid = "u", congregation = congregation)),
        )
    }

    @Test
    fun `a global admin without congregation has no emergency contacts or templates`() {
        assertEquals(listOf(PROFILE, SIGN_IN, GENERAL), settingsTabs(AppUser(uid = "u", isGlobalAdmin = true)))
    }

    @Test
    fun `without congregation only sign in and general remain`() {
        assertEquals(listOf(SIGN_IN, GENERAL), settingsTabs(AppUser(uid = "u")))
    }

    @Test
    fun `without account only general remains`() {
        assertEquals(listOf(GENERAL), settingsTabs(AppUser(uid = "u", congregation = congregation, hasAccount = false)))
    }

    @Test
    fun `only the absences and message templates lose their input on a tab switch`() {
        assertEquals(listOf(ABSENCES, MESSAGE_TEMPLATES), SettingsTab.entries.filter { it.losesInputOnSwitch })
    }
}
