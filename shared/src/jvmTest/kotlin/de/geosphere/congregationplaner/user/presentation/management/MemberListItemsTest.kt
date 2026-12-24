package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MemberListItemsTest {
    private val waiting = AppUser(uid = "new", email = "neu@example.com")
    private val lea = AppUser(uid = "lea", approved = true, profile = MemberProfile(firstName = "Lea"))
    private val members = listOf(waiting, previewFamily.head, lea) + previewFamily.relatives
    private val state = UserManagementUiState(
        members = members,
        listView = MemberListView.FAMILIES,
        memberPermissions = members.associate { it.uid to MemberPermissions(canEditProfile = it.uid != "lea") },
    )
    private val opened = mutableListOf<String>()

    private fun ComposeUiTest.showList(state: UserManagementUiState) = setContent {
        PreviewThemeWrapper { LazyColumn { memberItems(state) { opened += it.uid } } }
    }

    private fun ComposeUiTest.top(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test
    fun `the family view lists waiting members then families then the others`() = runComposeUiTest {
        showList(state)

        val order = listOf("neu@example.com", "Familie Muster", "Muster Max", "Muster Anna", "Ohne Familie", "Lea")
        assertEquals(order, order.sortedBy { top(it) })
        onNodeWithText("Ansprechpartner").assertIsDisplayed()
        onNodeWithText("Ehepartner").assertIsDisplayed()
    }

    @Test
    fun `a tapped person opens only with the right`() = runComposeUiTest {
        showList(state)

        onNodeWithText("Muster Anna").performClick()
        onNodeWithText("Lea").performClick()

        assertEquals(listOf("2"), opened)
    }

    @Test
    fun `the list of persons shows no families`() = runComposeUiTest {
        showList(state.copy(listView = MemberListView.PERSONS))

        onNodeWithText("Familie Muster").assertDoesNotExist()
        onNodeWithText("Muster Anna").assertIsDisplayed()
    }

    @Test
    fun `the service groups open by their name and list everybody else at the end`() = runComposeUiTest {
        val north = ServiceGroup("g1", "Gruppe Nord")
        val anna = AppUser(uid = "a", profile = MemberProfile(lastName = "Alt", serviceGroupId = "g1"))
        val groups = mutableListOf<ServiceGroup>()
        val grouped = state.copy(
            members = listOf(lea, anna),
            listView = MemberListView.SERVICE_GROUPS,
            serviceGroups = listOf(north, ServiceGroup("g2", "Gruppe Süd")),
            memberPermissions = mapOf("a" to MemberPermissions(canEditProfile = true)),
        )
        setContent {
            PreviewThemeWrapper { LazyColumn { memberItems(grouped, { groups += it }) { opened += it.uid } } }
        }

        val order = listOf("Gruppe Nord · 1", "Alt", "Gruppe Süd · 0", "Ohne Dienstgruppe", "Lea")
        assertEquals(order, order.sortedBy { top(it) })
        onNodeWithText("Gruppe Nord · 1").performClick()
        onNodeWithText("Alt").performClick()
        assertEquals(listOf(north), groups)
        assertEquals(listOf("a"), opened)
    }

    @Test
    fun `the chips switch the list view`() = runComposeUiTest {
        val chosen = mutableListOf<MemberListView>()
        setContent { PreviewThemeWrapper { ListViewChips(MemberListView.PERSONS) { chosen += it } } }

        onNodeWithText("Familien").performClick()

        assertEquals(listOf(MemberListView.FAMILIES), chosen)
    }

    @Test
    fun `the editor shows the phone numbers of the chosen head`() = runComposeUiTest {
        val head = previewFamily.head.copy(profile = previewFamily.head.profile.copy(mobilePhone = "+49 170 1"))
        val relative = previewFamily.relatives.first()
        setContent {
            PreviewThemeWrapper {
                Column { MemberFamilyFields(relative.profile, EditorFamily(head, listOf(head)), true, onChange = {}) }
            }
        }

        onNodeWithText("Handy: +49 170 1").assertIsDisplayed()
        assertTrue(top("Handy: +49 170 1") > top("Oberhaupt: Max Muster ▾"))
    }
}
