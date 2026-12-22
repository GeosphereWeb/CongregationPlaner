package de.geosphere.congregationplaner.user.presentation.access

import de.geosphere.congregationplaner.firestore.DemoModeGate
import de.geosphere.congregationplaner.notification.domain.usecase.CleanUpOldNotificationsUseCase
import de.geosphere.congregationplaner.notification.testing.FakeNotificationRepository
import de.geosphere.congregationplaner.user.domain.model.AdminContact
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.UserAccessState
import de.geosphere.congregationplaner.user.domain.usecase.GetAdminContactsUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveUserAccessUseCase
import de.geosphere.congregationplaner.user.testing.FakeAdminContactRepository
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testAuthUser
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UserAccessViewModelTest {
    private val authUser = testAuthUser()
    private val pending = AppUser(uid = "uid-1", approved = false)

    private val contacts = FakeAdminContactRepository()
    private val notifications = FakeNotificationRepository()
    private lateinit var repository: FakeUserRepository
    private lateinit var viewModel: UserAccessViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeUserRepository(pending)
        viewModel =
            UserAccessViewModel(
                ObserveUserAccessUseCase(repository),
                GetAdminContactsUseCase(contacts),
                CleanUpOldNotificationsUseCase(notifications),
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        DemoModeGate.set(false)
    }

    @Test
    fun `an authorized congregation admin cleans up old notifications once`() {
        val admin = AppUser(
            uid = "uid-1",
            approved = true,
            roles = setOf(CongregationRole.CONGREGATION_ADMIN),
            congregation = testCongregation,
        )
        repository.user.value = admin

        viewModel.onSignedIn(authUser, testCongregation)
        repository.user.value = admin.copy(displayName = "Neuer Name")

        assertEquals(listOf(testCongregation), notifications.deletes.map { it.first })
    }

    @Test
    fun `a plain member does not clean up notifications`() {
        repository.user.value = AppUser(uid = "uid-1", approved = true, congregation = testCongregation)

        viewModel.onSignedIn(authUser, testCongregation)

        assertIs<UserAccessState.Authorized>(viewModel.accessState.value)
        assertTrue(notifications.deletes.isEmpty())
    }

    @Test
    fun `a failed cleanup keeps the admin authorized`() {
        notifications.deleteResult = Result.failure(IllegalStateException("offline"))
        repository.user.value = AppUser(
            uid = "uid-1",
            approved = true,
            roles = setOf(CongregationRole.CONGREGATION_ADMIN),
            congregation = testCongregation,
        )

        viewModel.onSignedIn(authUser, testCongregation)

        assertIs<UserAccessState.Authorized>(viewModel.accessState.value)
        assertEquals(1, notifications.deletes.size)
    }

    @Test
    fun `a demo member switches the write gate on until signing out`() {
        repository.user.value = AppUser(uid = "uid-1", approved = true, isDemo = true)

        viewModel.onSignedIn(authUser, testCongregation)

        assertIs<UserAccessState.Authorized>(viewModel.accessState.value)
        assertTrue(DemoModeGate.active.value)
        viewModel.onSignedOut()
        assertFalse(DemoModeGate.active.value)
    }

    @Test
    fun `switching to a normal member switches the write gate off`() {
        repository.user.value = AppUser(uid = "uid-1", approved = true, isDemo = true)
        viewModel.onSignedIn(authUser, testCongregation)

        repository.user.value = AppUser(uid = "uid-1", approved = true)
        viewModel.refresh()

        assertFalse(DemoModeGate.active.value)
    }

    @Test
    fun `state is loading until the session is known`() {
        assertEquals(UserAccessState.Loading, viewModel.accessState.value)
    }

    @Test
    fun `signed out session is unauthenticated`() {
        viewModel.onSignedOut()

        assertEquals(UserAccessState.Unauthenticated, viewModel.accessState.value)
    }

    @Test
    fun `signed in user without congregation must select one`() {
        viewModel.onSignedIn(authUser, null)

        assertEquals(UserAccessState.CongregationRequired, viewModel.accessState.value)
        assertEquals(0, repository.loadCount)
    }

    @Test
    fun `global login without admin entry gets no member document and no admin contacts`() {
        viewModel.onSignedIn(authUser, testCongregation, globalLogin = true)

        assertEquals(UserAccessState.NotGlobalAdmin(authUser.email), viewModel.accessState.value)
        assertEquals(0, repository.loadCount)
        assertEquals(AdminContactsState.Loading, viewModel.adminContacts.value)
    }

    @Test
    fun `signed in user follows approval changes in the selected congregation`() {
        viewModel.onSignedIn(authUser, testCongregation)
        assertEquals(UserAccessState.NeedsApproval(pending), viewModel.accessState.value)
        assertEquals(testCongregation, repository.requestedCongregation)

        val approved = pending.copy(
            approved = true,
            roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        )
        repository.user.value = approved
        assertEquals(UserAccessState.Authorized(approved), viewModel.accessState.value)
    }

    @Test
    fun `refresh reloads the user only while signed in`() {
        viewModel.refresh()
        assertEquals(0, repository.loadCount)

        viewModel.onSignedIn(authUser, testCongregation)
        viewModel.refresh()
        assertEquals(2, repository.loadCount)

        viewModel.onSignedOut()
        viewModel.refresh()
        assertEquals(2, repository.loadCount)
    }

    @Test
    fun `admins are loaded while the user waits for approval`() {
        contacts.contacts = listOf(AdminContact("a1", "Anna", "Admin"))

        viewModel.onSignedIn(authUser, testCongregation)

        assertEquals(
            AdminContactsState.Loaded(listOf(AdminContact("a1", "Anna", "Admin"))),
            viewModel.adminContacts.value,
        )
    }

    @Test
    fun `no admins is an empty list`() {
        viewModel.onSignedIn(authUser, testCongregation)

        assertEquals(AdminContactsState.Loaded(emptyList()), viewModel.adminContacts.value)
    }

    @Test
    fun `failing to load the admins is reported`() {
        contacts.getResult = Result.failure(IllegalStateException("denied"))

        viewModel.onSignedIn(authUser, testCongregation)

        assertEquals(AdminContactsState.Failed, viewModel.adminContacts.value)
    }

    @Test
    fun `admins are not loaded without a signed in user or after approval`() {
        assertEquals(AdminContactsState.Loading, viewModel.adminContacts.value)

        viewModel.onSignedIn(authUser, testCongregation)
        repository.user.value = pending.copy(approved = true)

        assertEquals(AdminContactsState.Loading, viewModel.adminContacts.value)
    }

    @Test
    fun `refresh loads the admins again`() {
        viewModel.onSignedIn(authUser, testCongregation)
        val before = contacts.calls.count { it == "get" }

        viewModel.refresh()

        assertTrue(contacts.calls.count { it == "get" } > before)
    }
}
