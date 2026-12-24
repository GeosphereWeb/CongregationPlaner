package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.event.domain.permission.SpecialEventPolicy
import de.geosphere.congregationplaner.midweek.domain.permission.MidweekPermissionPolicy
import de.geosphere.congregationplaner.organization.domain.permission.OrganizationPermissionPolicy
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal fun navigationAccess() = NavigationAccess(
    UserPermissionPolicy(),
    TalkSchedulePermissionPolicy(),
    MidweekPermissionPolicy(),
    OrganizationPermissionPolicy(),
    TalkReferenceDataPolicy(),
    SpecialEventPolicy(),
)

class NavigationAccessTest {
    private val access = navigationAccess()

    private fun member(vararg roles: CongregationRole) = AppUser(uid = "u", approved = true, roles = roles.toSet())

    private val assistant = MemberProfile(serviceGroupId = "g1", serviceGroupRole = ServiceGroupRole.ASSISTANT)

    @Test
    fun `an assistant without role sees only the own service group`() {
        val member = member().copy(profile = assistant)

        assertEquals(listOf(CongregationSection.MY_SERVICE_GROUP), access.visibleFor(member).congregationSections)
        assertEquals(emptyList(), access.visibleFor(member.copy(approved = false)).congregationSections)
        assertEquals(
            emptyList(),
            access.visibleFor(member.copy(profile = MemberProfile(serviceGroupId = "g1"))).congregationSections,
        )
    }

    @Test
    fun `an admin with a task also sees the own service group`() {
        val admin = member(CongregationRole.CONGREGATION_ADMIN)
        val own = access.visibleFor(admin.copy(profile = assistant)).congregationSections

        assertEquals(access.visibleFor(admin).congregationSections + CongregationSection.MY_SERVICE_GROUP, own)
    }

    @Test
    fun `a member without role sees only home and settings`() {
        val visible = access.visibleFor(member())

        assertEquals(listOf(TopLevelDestination.HOME, TopLevelDestination.SETTINGS), visible.topLevel)
        assertEquals(emptyList(), visible.congregationSections)
        assertEquals(emptyList(), visible.globalSections)
    }

    @Test
    fun `a talk planner sees only the talk planning`() {
        val visible = access.visibleFor(member(CongregationRole.TALK_PLANNER))

        assertEquals(
            listOf(TopLevelDestination.HOME, TopLevelDestination.CONGREGATION, TopLevelDestination.SETTINGS),
            visible.topLevel,
        )
        assertEquals(CongregationSection.talkPlanning, visible.congregationSections)
    }

    @Test
    fun `a talk helper sees the talk planning without requests and import and export`() {
        val visible = access.visibleFor(member(CongregationRole.TALK_HELPER))

        assertEquals(
            CongregationSection.talkPlanning -
                setOf(
                    CongregationSection.TALK_REQUESTS,
                    CongregationSection.CONGREGATION_TALKS,
                    CongregationSection.TALK_IMPORT_EXPORT,
                ),
            visible.congregationSections,
        )
    }

    @Test
    fun `a planner has the congregation talks tab after the requests`() {
        val sections = access.visibleFor(member(CongregationRole.TALK_PLANNER)).congregationSections

        assertEquals(
            sections.indexOf(CongregationSection.TALK_REQUESTS) + 1,
            sections.indexOf(CongregationSection.CONGREGATION_TALKS),
        )
    }

    @Test
    fun `a task planner sees only the midweek planning`() {
        val visible = access.visibleFor(member(CongregationRole.TASK_PLANNER))

        assertEquals(listOf(CongregationSection.MIDWEEK_PLANNING), visible.congregationSections)
    }

    @Test
    fun `a notification sender sees only the announcements`() {
        val visible = access.visibleFor(member(CongregationRole.NOTIFICATION_SENDER))

        assertEquals(listOf(CongregationSection.ANNOUNCEMENTS), visible.congregationSections)
    }

    @Test
    fun `an admin sees the administration but no planning`() {
        val visible = access.visibleFor(member(CongregationRole.CONGREGATION_ADMIN))

        assertEquals(
            listOf(
                CongregationSection.GENERAL_DATA,
                CongregationSection.USER_MANAGEMENT,
                CongregationSection.SPECIAL_EVENTS,
                CongregationSection.EVENT_TYPES,
            ),
            visible.congregationSections,
        )
        assertEquals(emptyList(), visible.globalSections)
    }

    @Test
    fun `an admin who is also talk planner sees administration and talk planning`() {
        val visible = access.visibleFor(
            member(CongregationRole.CONGREGATION_ADMIN, CongregationRole.TALK_PLANNER),
        )

        assertEquals(
            listOf(
                CongregationSection.GENERAL_DATA,
                CongregationSection.USER_MANAGEMENT,
                CongregationSection.SPECIAL_EVENTS,
                CongregationSection.EVENT_TYPES,
            ) +
                CongregationSection.talkPlanning,
            visible.congregationSections,
        )
    }

    @Test
    fun `all roles together show every congregation section`() {
        val visible = access.visibleFor(member(*CongregationRole.entries.toTypedArray()).copy(profile = assistant))

        assertEquals(CongregationSection.entries, visible.congregationSections)
        assertEquals(emptyList(), visible.globalSections)
    }

    @Test
    fun `a global admin sees only the global administration`() {
        val visible = access.visibleFor(AppUser(uid = "g", approved = true, isGlobalAdmin = true))

        assertEquals(
            listOf(TopLevelDestination.HOME, TopLevelDestination.GLOBAL_ADMIN, TopLevelDestination.SETTINGS),
            visible.topLevel,
        )
        assertEquals(GlobalSection.entries, visible.globalSections)
        assertEquals(emptyList(), visible.congregationSections)
    }

    @Test
    fun `a global admin with a congregation role also sees that area`() {
        val visible = access.visibleFor(
            AppUser(
                uid = "g",
                approved = true,
                isGlobalAdmin = true,
                roles = setOf(CongregationRole.TALK_PLANNER),
            ),
        )

        assertEquals(TopLevelDestination.GLOBAL_ADMIN, visible.topLevel[2])
        assertEquals(CongregationSection.talkPlanning, visible.congregationSections)
        assertEquals(GlobalSection.entries, visible.globalSections)
    }

    @Test
    fun `only global admins maintain the app version`() {
        val globalAdmin = AppUser(uid = "g", isGlobalAdmin = true)

        assertTrue(GlobalSection.APP_VERSION in access.visibleFor(globalAdmin).globalSections)
        assertEquals(emptyList(), access.visibleFor(member(CongregationRole.CONGREGATION_ADMIN)).globalSections)
    }

    @Test
    fun `an unapproved admin sees nothing but home and settings`() {
        val visible = access.visibleFor(member(CongregationRole.CONGREGATION_ADMIN).copy(approved = false))

        assertEquals(listOf(TopLevelDestination.HOME, TopLevelDestination.SETTINGS), visible.topLevel)
    }
}
