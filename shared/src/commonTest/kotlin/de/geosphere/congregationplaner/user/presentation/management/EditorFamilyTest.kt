package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_landline
import congregationplaner.shared.generated.resources.member_mobile
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditorFamilyTest {
    private val max = AppUser(uid = "max", profile = MemberProfile(lastName = "Muster", firstName = "Max"))
    private val anna = AppUser(
        uid = "anna",
        profile = MemberProfile(lastName = "Muster", firstName = "Anna", familyHeadId = "max").normalized(),
    )
    private val tim = AppUser(
        uid = "tim",
        profile = MemberProfile(lastName = "Muster", firstName = "Tim", familyHeadId = "max").normalized(),
    )
    private val state = UserManagementUiState(members = listOf(max, anna, tim))

    @Test
    fun `a head sees his family and cannot choose a head`() {
        val family = state.copy(editor = MemberEditorState(max.profile, max)).editorFamily

        assertTrue(family.isHead)
        assertEquals("Anna Muster, Tim Muster", family.relativesText)
        assertTrue(family.candidates.isEmpty())
    }

    @Test
    fun `a relative sees the chosen head and the candidates`() {
        val family = state.copy(editor = MemberEditorState(anna.profile, anna)).editorFamily

        assertFalse(family.isHead)
        assertEquals(max, family.head)
        assertEquals(listOf(max), family.candidates)
    }

    @Test
    fun `a new person may choose every head`() {
        val family = state.copy(editor = MemberEditorState()).editorFamily

        assertEquals(null, family.head)
        assertEquals(listOf(max), family.candidates)
        assertFalse(family.isHead)
    }

    @Test
    fun `the phone numbers of the head are shown with their kind`() {
        val head = max.copy(profile = max.profile.copy(mobilePhone = "+49 170 1", landlinePhone = "+49 30 2"))

        assertEquals(
            listOf(
                UiText(Res.string.member_mobile, listOf("+49 170 1")),
                UiText(Res.string.member_landline, listOf("+49 30 2")),
            ),
            EditorFamily(head = head).headPhones,
        )
    }

    @Test
    fun `a head without phone numbers shows none`() {
        assertTrue(EditorFamily(head = max).headPhones.isEmpty())
        assertTrue(EditorFamily().headPhones.isEmpty())
    }

    @Test
    fun `members waiting for approval are listed apart from the others without family`() {
        val waiting = AppUser(uid = "new", email = "neu@example.com")
        val lea = AppUser(uid = "lea", approved = true)
        // Without an account nobody waits for an approval.
        val child = AppUser(uid = "kai", hasAccount = false)
        val list = UserManagementUiState(members = listOf(waiting, max, anna, lea, child)).familyList

        assertEquals(listOf(waiting), list.waiting)
        assertEquals(listOf("max"), list.families.map { it.head.uid })
        assertEquals(listOf(lea, child), list.withoutFamily)
    }
}
