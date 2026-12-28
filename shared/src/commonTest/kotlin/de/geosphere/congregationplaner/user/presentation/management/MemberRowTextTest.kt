package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.duty_leader
import congregationplaner.shared.generated.resources.gender_female
import congregationplaner.shared.generated.resources.member_badge_demo
import congregationplaner.shared.generated.resources.member_badge_open
import congregationplaner.shared.generated.resources.member_baptized_lower
import congregationplaner.shared.generated.resources.member_brother
import congregationplaner.shared.generated.resources.member_contact_person
import congregationplaner.shared.generated.resources.member_group_duty
import congregationplaner.shared.generated.resources.member_login
import congregationplaner.shared.generated.resources.member_member
import congregationplaner.shared.generated.resources.member_no_account
import congregationplaner.shared.generated.resources.member_sister
import congregationplaner.shared.generated.resources.member_waiting
import congregationplaner.shared.generated.resources.member_you
import congregationplaner.shared.generated.resources.relation_spouse
import congregationplaner.shared.generated.resources.role_congregation_admin
import congregationplaner.shared.generated.resources.role_talk_planner
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MemberRowTextTest {
    @Test
    fun `the login email is shown only for members with an account`() {
        assertEquals(
            UiText(Res.string.member_login, listOf("max@example.com")),
            memberLoginEmail(AppUser(uid = "1", email = "max@example.com")),
        )
        assertNull(memberLoginEmail(AppUser(uid = "2", email = " ")))
        assertNull(memberLoginEmail(AppUser(uid = "3")))
        assertNull(memberLoginEmail(AppUser(uid = "4", email = "kind@example.com", hasAccount = false)))
    }
    private val brother = MemberProfile(lastName = "Muster", firstName = "Max", gender = Gender.MALE)

    @Test
    fun `the subtitle shows the brother and his roles`() {
        val member = AppUser(
            uid = "1",
            approved = true,
            roles = setOf(CongregationRole.TALK_PLANNER, CongregationRole.CONGREGATION_ADMIN),
            profile = brother.copy(baptized = true),
        )

        assertEquals(
            listOf(
                UiText(Res.string.member_brother),
                UiText(Res.string.role_congregation_admin),
                UiText(Res.string.role_talk_planner),
            ),
            memberSubtitle(member),
        )
    }

    @Test
    fun `the subtitle names the service group and the task`() {
        val group = ServiceGroup("g1", "Gruppe Nord")
        val leader = AppUser(
            uid = "1",
            approved = true,
            roles = setOf(CongregationRole.TALK_PLANNER),
            profile = brother.copy(baptized = true, serviceGroupRole = ServiceGroupRole.LEADER),
        )
        val sister = AppUser(
            uid = "2",
            approved = true,
            profile = MemberProfile(gender = Gender.FEMALE, baptized = true),
        )

        assertEquals(
            listOf(
                UiText(Res.string.member_brother),
                UiText(Res.string.member_group_duty, listOf("Gruppe Nord", UiText(Res.string.duty_leader))),
                UiText(Res.string.role_talk_planner),
            ),
            memberSubtitle(leader, group),
        )
        assertEquals(listOf(UiText(Res.string.member_sister), rawText("Gruppe Nord")), memberSubtitle(sister, group))
    }

    @Test
    fun `a pending user waits for approval and gets the badge`() {
        val pending = AppUser(uid = "1", email = "neu@beispiel.de")

        assertEquals(listOf(UiText(Res.string.member_waiting)), memberSubtitle(pending))
        assertEquals(UiText(Res.string.member_badge_open), memberBadge(pending))
    }

    @Test
    fun `a member in demo mode is marked in the list but a pending one shows open first`() {
        val demo = AppUser(uid = "d", approved = true, isDemo = true)

        assertEquals(UiText(Res.string.member_badge_demo), memberBadge(demo))
        assertEquals(UiText(Res.string.member_badge_open), memberBadge(demo.copy(approved = false)))
    }

    @Test
    fun `an unbaptized person without account shows the gender and is never pending`() {
        val person = AppUser(
            uid = "1",
            hasAccount = false,
            profile = MemberProfile(lastName = "Muster", firstName = "Lena", gender = Gender.FEMALE),
        )

        assertEquals(
            listOf(UiText(Res.string.gender_female), UiText(Res.string.member_no_account)),
            memberSubtitle(person),
        )
        assertNull(memberBadge(person))
    }

    @Test
    fun `an approved member without details is a member`() {
        val member = AppUser(uid = "1", approved = true)

        assertEquals(listOf(UiText(Res.string.member_member)), memberSubtitle(member))
        assertNull(memberBadge(member))
    }

    @Test
    fun `an approved sister without role is shown as sister`() {
        val sister = AppUser(
            uid = "1",
            approved = true,
            profile = MemberProfile(gender = Gender.FEMALE, baptized = true),
        )

        assertEquals(listOf(UiText(Res.string.member_sister)), memberSubtitle(sister))
        // Without a gender only the baptism is known.
        assertEquals(
            listOf(UiText(Res.string.member_baptized_lower)),
            memberSubtitle(sister.copy(profile = MemberProfile(baptized = true))),
        )
    }

    @Test
    fun `the own member is marked`() {
        val member = AppUser(uid = "1", approved = true, profile = brother)

        assertEquals(UiText(Res.string.member_you, listOf("Muster Max")), memberTitle(member, isCurrentUser = true))
        assertEquals(rawText("Muster Max"), memberTitle(member, isCurrentUser = false))
    }

    @Test
    fun `the family role names the contact person and the relation`() {
        val spouse = AppUser(
            uid = "2",
            profile = MemberProfile(familyHeadId = "1", relationToHead = FamilyRelation.SPOUSE),
        )

        assertEquals(UiText(Res.string.member_contact_person), familyRole(AppUser(uid = "1"), isHead = true))
        assertEquals(UiText(Res.string.relation_spouse), familyRole(spouse, isHead = false))
        assertNull(familyRole(AppUser(uid = "3"), isHead = false))
    }
}
