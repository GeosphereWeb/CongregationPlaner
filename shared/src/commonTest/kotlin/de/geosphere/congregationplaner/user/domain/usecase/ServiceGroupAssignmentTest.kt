package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What saving a member means for the service group of the member and the family (ADR-0055). */
class ServiceGroupAssignmentTest {
    private val policy = UserPermissionPolicy()
    private val admin = AppUser(
        uid = "admin",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        congregation = testCongregation,
    )
    private val brother = MemberProfile(gender = Gender.MALE, baptized = true)
    private val elder = brother.copy(appointment = Appointment.ELDER)

    private val head = AppUser(uid = "head", profile = elder.copy(serviceGroupId = "old"))
    private val wife = relative("wife", FamilyRelation.SPOUSE, MemberProfile(serviceGroupId = "old"))
    private val child = relative("child", FamilyRelation.CHILD, MemberProfile())
    private val moved = relative("moved", FamilyRelation.CHILD, MemberProfile(serviceGroupId = "third"))
    private val assistant = relative(
        "assistant",
        FamilyRelation.CHILD,
        brother.copy(serviceGroupId = "old", serviceGroupRole = ServiceGroupRole.ASSISTANT),
    )

    private fun relative(uid: String, relation: FamilyRelation, profile: MemberProfile) =
        AppUser(uid = uid, profile = profile.copy(familyHeadId = "head", relationToHead = relation))

    private fun AppUser.inGroup(id: String?, role: ServiceGroupRole? = null) =
        copy(profile = profile.copy(serviceGroupId = id, serviceGroupRole = role))

    @Test
    fun `a second leader is rejected with the name of the first`() = runBlocking {
        val leader = AppUser(uid = "l", profile = elder.copy(firstName = "Max", lastName = "Muster"))
            .inGroup("g1", ServiceGroupRole.LEADER)
        val repository = FakeUserRepository(members = listOf(leader, head))
        val update = UpdateMemberProfileUseCase(repository, policy)

        val error = update(admin, head.inGroup("g1", ServiceGroupRole.LEADER)).exceptionOrNull()

        assertIs<ServiceGroupException.LeaderExists>(error)
        assertEquals("Die Gruppe hat schon einen Gruppenleiter: Max Muster.", error.message)
        assertTrue(repository.updatedProfiles.isEmpty())
        // The leader himself can be saved again, and another group may get a leader.
        update(admin, leader).getOrThrow()
        update(admin, head.inGroup("g2", ServiceGroupRole.LEADER)).getOrThrow()
        assertEquals(listOf("l", "head"), repository.updatedProfiles.map { it.uid })
    }

    @Test
    fun `a task without the qualification is rejected`(): Unit = runBlocking {
        val update = UpdateMemberProfileUseCase(FakeUserRepository(), policy)
        val member = AppUser(uid = "1", profile = brother)

        assertIs<ServiceGroupException.RoleNotAllowed>(
            update(admin, member.inGroup("g1", ServiceGroupRole.LEADER)).exceptionOrNull(),
        )
        update(admin, member.inGroup("g1", ServiceGroupRole.ASSISTANT)).getOrThrow()
    }

    @Test
    fun `the family follows the head into the new group`() = runBlocking {
        val repository = FakeUserRepository(members = listOf(head, wife, child, moved, assistant))

        UpdateMemberProfileUseCase(repository, policy)(admin, head.inGroup("new")).getOrThrow()

        // The head comes last: until then a second attempt still finds the old group.
        assertEquals(listOf("assistant", "child", "wife", "head"), repository.updatedProfiles.map { it.uid })
        assertTrue(repository.updatedProfiles.all { it.profile.serviceGroupId == "new" })
        assertNull(repository.updatedProfiles.single { it.uid == "assistant" }.profile.serviceGroupRole)
        assertEquals(wife.inGroup("new"), repository.updatedProfiles.single { it.uid == "wife" })
    }

    @Test
    fun `a head leaving every group does not move the family`() = runBlocking {
        val repository = FakeUserRepository(members = listOf(head, wife, child))

        UpdateMemberProfileUseCase(repository, policy)(admin, head.inGroup(null)).getOrThrow()

        assertEquals(listOf("head"), repository.updatedProfiles.map { it.uid })
    }

    @Test
    fun `saving the head without a new group leaves the family alone`() = runBlocking {
        val repository = FakeUserRepository(members = listOf(head, wife, child))

        UpdateMemberProfileUseCase(repository, policy)(admin, head).getOrThrow()

        assertEquals(listOf("head"), repository.updatedProfiles.map { it.uid })
    }

    @Test
    fun `saving again completes a group change that failed halfway`() = runBlocking {
        // The wife was moved before the connection broke; the head still names the old group.
        val repository = FakeUserRepository(members = listOf(head, wife.inGroup("new"), child, assistant))
        val update = UpdateMemberProfileUseCase(repository, policy)
        repository.updateProfileResult = Result.failure(IllegalStateException("offline"))

        assertEquals("offline", update(admin, head.inGroup("new")).exceptionOrNull()?.message)
        assertTrue(repository.updatedProfiles.isEmpty())

        repository.updateProfileResult = Result.success(Unit)
        update(admin, head.inGroup("new")).getOrThrow()
        assertEquals(listOf("assistant", "child", "head"), repository.updatedProfiles.map { it.uid })
    }

    @Test
    fun `a new relative without group joins the group of the head`() = runBlocking {
        val single = AppUser(uid = "single")
        val repository = FakeUserRepository(members = listOf(head, single, wife))
        val update = UpdateMemberProfileUseCase(repository, policy)
        val joining = MemberProfile(
            lastName = "Muster",
            firstName = "Tim",
            familyHeadId = "head",
            relationToHead = FamilyRelation.CHILD,
        )

        assertEquals("old", update(admin, single.copy(profile = joining)).getOrThrow().profile.serviceGroupId)
        val inOtherGroup = single.copy(profile = joining.copy(serviceGroupId = "third"))
        assertEquals("third", update(admin, inOtherGroup).getOrThrow().profile.serviceGroupId)
        val created = CreateMemberWithoutAccountUseCase(repository, policy)(admin, joining).getOrThrow()
        assertEquals("old", created.profile.serviceGroupId)

        // An existing relative can be taken out of the group again.
        assertNull(update(admin, wife.inGroup(null)).getOrThrow().profile.serviceGroupId)
    }

    @Test
    fun `a person without account cannot be recorded as second leader`(): Unit = runBlocking {
        val repository = FakeUserRepository(members = listOf(head.inGroup("g1", ServiceGroupRole.LEADER)))
        val second = elder.copy(
            lastName = "Berg",
            firstName = "Tim",
            serviceGroupId = "g1",
            serviceGroupRole = ServiceGroupRole.LEADER,
        )

        assertIs<ServiceGroupException.LeaderExists>(
            CreateMemberWithoutAccountUseCase(repository, policy)(admin, second).exceptionOrNull(),
        )
        assertTrue(repository.createdMembers.isEmpty())
    }
}
