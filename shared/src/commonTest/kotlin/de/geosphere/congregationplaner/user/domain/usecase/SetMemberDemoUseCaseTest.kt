package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SetMemberDemoUseCaseTest {
    private val repository = FakeUserRepository()
    private val useCase = SetMemberDemoUseCase(repository, UserPermissionPolicy())
    private val admin = AppUser(
        uid = "admin",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        congregation = testCongregation,
    )
    private val member = AppUser(uid = "1", approved = true, congregation = testCongregation)

    @Test
    fun `an admin puts a member into demo mode and back`() = runBlocking {
        assertTrue(useCase(admin, member, true).getOrThrow().isDemo)
        assertFalse(useCase(admin, member.copy(isDemo = true), false).getOrThrow().isDemo)
        assertEquals(listOf(true, false), repository.updatedMembers.map { it.isDemo })
    }

    @Test
    fun `an admin cannot change their own demo mode`() = runBlocking {
        assertIs<MemberProfileException.NotAllowed>(useCase(admin, admin, true).exceptionOrNull())
        assertTrue(repository.updatedMembers.isEmpty())
    }

    @Test
    fun `a member without admin role cannot set demo mode`() = runBlocking {
        val planner = admin.copy(uid = "planner", roles = setOf(CongregationRole.TALK_PLANNER))

        assertIs<MemberProfileException.NotAllowed>(useCase(planner, member, true).exceptionOrNull())
        assertTrue(repository.updatedMembers.isEmpty())
    }

    @Test
    fun `a member without account cannot get demo mode`() = runBlocking {
        val withoutAccount = member.copy(hasAccount = false)

        assertIs<MemberProfileException.AccessWithoutAccount>(useCase(admin, withoutAccount, true).exceptionOrNull())
        assertFalse(useCase(admin, withoutAccount, false).getOrThrow().isDemo)
    }
}
