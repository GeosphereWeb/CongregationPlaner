package de.geosphere.congregationplaner.notification.domain

import de.geosphere.congregationplaner.notification.domain.usecase.CleanUpOldNotificationsUseCase
import de.geosphere.congregationplaner.notification.testing.FakeNotificationRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class CleanUpOldNotificationsUseCaseTest {
    private val repository = FakeNotificationRepository()
    private val cleanUp = CleanUpOldNotificationsUseCase(repository)
    private val now = Instant.parse("2026-12-22T10:00:00Z")
    private val admin = AppUser(
        uid = "admin",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        congregation = testCongregation,
    )

    @Test
    fun `an approved congregation admin deletes notifications older than 31 days`() = runTest {
        val result = cleanUp(admin, now)

        assertTrue(result.isSuccess)
        assertEquals(listOf(testCongregation to Instant.parse("2026-11-21T10:00:00Z")), repository.deletes)
    }

    @Test
    fun `a member without the admin role deletes nothing`() = runTest {
        val result = cleanUp(admin.copy(roles = setOf(CongregationRole.TALK_PLANNER)), now)

        assertTrue(result.isSuccess)
        assertTrue(repository.deletes.isEmpty())
    }

    @Test
    fun `a pending admin deletes nothing`() = runTest {
        cleanUp(admin.copy(approved = false), now)

        assertTrue(repository.deletes.isEmpty())
    }

    @Test
    fun `a demo admin deletes nothing`() = runTest {
        cleanUp(admin.copy(isDemo = true), now)

        assertTrue(repository.deletes.isEmpty())
    }

    @Test
    fun `an admin without a congregation deletes nothing`() = runTest {
        cleanUp(admin.copy(congregation = null), now)

        assertTrue(repository.deletes.isEmpty())
    }

    @Test
    fun `a failed delete is passed on`() = runTest {
        repository.deleteResult = Result.failure(IllegalStateException("offline"))

        assertTrue(cleanUp(admin, now).isFailure)
    }
}
