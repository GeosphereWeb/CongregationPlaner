package de.geosphere.congregationplaner.user.domain.usecase

import app.cash.turbine.test
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.testing.FakeServiceGroupRepository
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServiceGroupUseCasesTest {
    private val policy = UserPermissionPolicy()
    private val admin = AppUser(
        uid = "admin",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        congregation = testCongregation,
    )
    private val north = ServiceGroup("g1", "Gruppe Nord")
    private val south = ServiceGroup("g2", "gruppe Süd")
    private val elder = MemberProfile(gender = Gender.MALE, baptized = true, appointment = Appointment.ELDER)
    private val leader = AppUser(
        uid = "leader",
        approved = true,
        congregation = testCongregation,
        profile = elder.copy(
            lastName = "Muster",
            serviceGroupId = "g1",
            serviceGroupRole = ServiceGroupRole.LEADER,
        ),
    )

    @Test
    fun `groups are sorted by name and only read for admins`() = runBlocking {
        val repository = FakeServiceGroupRepository(listOf(south, north))
        val observe = ObserveServiceGroupsUseCase(repository, policy)

        assertTrue(observe(leader).first().isEmpty())
        assertNull(repository.requestedCongregation)
        assertEquals(listOf(north, south), observe(admin).first())
    }

    @Test
    fun `names are trimmed and must be unique and within the limit`(): Unit = runBlocking {
        val repository = FakeServiceGroupRepository(listOf(north))
        val save = SaveServiceGroupUseCase(repository, policy)

        assertEquals("Ost", save(admin, ServiceGroup(name = " Ost ")).getOrThrow().name)
        assertIs<ServiceGroupException.InvalidName>(save(admin, ServiceGroup(name = " ")).exceptionOrNull())
        assertIs<ServiceGroupException.InvalidName>(save(admin, ServiceGroup(name = "x".repeat(41))).exceptionOrNull())
        save(admin, ServiceGroup(name = "x".repeat(40))).getOrThrow()
        assertIs<ServiceGroupException.DuplicateName>(
            save(admin, ServiceGroup(name = "gruppe nord")).exceptionOrNull(),
        )
        assertEquals("gruppe nord", save(admin, north.copy(name = "gruppe nord")).getOrThrow().name)
        assertIs<ServiceGroupException.NotAllowed>(save(leader, north).exceptionOrNull())
    }

    @Test
    fun `a failure while reading the groups is reported when saving`() = runBlocking {
        val repository = FakeServiceGroupRepository()
        repository.observeError = IllegalStateException("offline")

        val result = SaveServiceGroupUseCase(repository, policy)(admin, ServiceGroup(name = "Ost"))

        assertEquals("offline", result.exceptionOrNull()?.message)
    }

    @Test
    fun `deleting a group first releases its members`() = runBlocking {
        val other = AppUser(uid = "other", profile = MemberProfile(serviceGroupId = "g2"))
        val users = FakeUserRepository(members = listOf(leader, other))
        val groups = FakeServiceGroupRepository(listOf(north, south))
        val delete = DeleteServiceGroupUseCase(users, groups, policy)

        delete(admin, "g1").getOrThrow()

        val released = users.updatedProfiles.single()
        assertEquals("leader", released.uid)
        assertEquals(elder.copy(lastName = "Muster"), released.profile)
        assertEquals(listOf("g1"), groups.deletedIds)
    }

    @Test
    fun `a group stays while one of its members could not be released`() = runBlocking {
        val users = FakeUserRepository(members = listOf(leader))
        users.updateProfileResult = Result.failure(IllegalStateException("offline"))
        val groups = FakeServiceGroupRepository(listOf(north))
        val delete = DeleteServiceGroupUseCase(users, groups, policy)

        assertEquals("offline", delete(admin, "g1").exceptionOrNull()?.message)
        assertTrue(groups.deletedIds.isEmpty())
    }

    @Test
    fun `deleting needs an admin and an id`(): Unit = runBlocking {
        val delete = DeleteServiceGroupUseCase(FakeUserRepository(), FakeServiceGroupRepository(), policy)

        assertIs<ServiceGroupException.NotAllowed>(delete(leader, "g1").exceptionOrNull())
        assertIs<IllegalArgumentException>(delete(admin, " ").exceptionOrNull())
    }

    @Test
    fun `a leader sees the members of the own group sorted by last name`() = runBlocking {
        val anna = AppUser(uid = "anna", profile = MemberProfile(lastName = "Alt", serviceGroupId = "g1"))
        val other = AppUser(uid = "other", profile = MemberProfile(serviceGroupId = "g2"))
        val observe = ObserveOwnServiceGroupUseCase(
            FakeUserRepository(members = listOf(leader, other, anna)),
            FakeServiceGroupRepository(listOf(north)),
            policy,
        )

        assertEquals(OwnServiceGroup("Gruppe Nord", listOf(anna, leader)), observe(leader).first())
    }

    @Test
    fun `the own group is not queried without approval or task`() = runTest {
        val users = FakeUserRepository(members = listOf(leader))
        val groups = FakeServiceGroupRepository(listOf(north))
        val observe = ObserveOwnServiceGroupUseCase(users, groups, policy)

        listOf(
            leader.copy(approved = false),
            leader.copy(profile = leader.profile.copy(serviceGroupRole = null)),
            leader.copy(congregation = null),
        ).forEach { user ->
            observe(user).test {
                assertNull(awaitItem())
                awaitComplete()
            }
        }
        assertNull(users.requestedCongregation)
        assertNull(groups.requestedCongregation)
    }

    @Test
    fun `a deleted own group is reported as none`() = runBlocking {
        val observe = ObserveOwnServiceGroupUseCase(
            FakeUserRepository(members = listOf(leader)),
            FakeServiceGroupRepository(),
            policy,
        )

        assertNull(observe(leader).first())
    }
}
