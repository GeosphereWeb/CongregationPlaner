package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_firebase_init
import congregationplaner.shared.generated.resources.login_firebase_missing
import congregationplaner.shared.generated.resources.login_offline
import congregationplaner.shared.generated.resources.password_digit
import de.geosphere.congregationplaner.auth.domain.repository.ConnectivityRepository
import de.geosphere.congregationplaner.auth.domain.usecase.GetSignedInUserUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.ObserveConnectivityUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.RefreshCurrentUserUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.ResendVerificationEmailUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.SignOutUseCase
import de.geosphere.congregationplaner.auth.testing.FakeAuthRepository
import de.geosphere.congregationplaner.auth.testing.FakeAuthUser
import de.geosphere.congregationplaner.presentation.text.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    private lateinit var repository: FakeAuthRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeAuthRepository()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val online = MutableStateFlow(true)

    private fun createViewModel() = SessionViewModel(
        GetSignedInUserUseCase(repository),
        SignOutUseCase(repository),
        RefreshCurrentUserUseCase(repository),
        ResendVerificationEmailUseCase(repository),
        ObserveConnectivityUseCase(
            object : ConnectivityRepository {
                override fun observeOnline(): Flow<Boolean> = online
            },
        ),
    )

    @Test
    fun `the status follows the connection once firebase is ready`() {
        val viewModel = createViewModel()
        online.value = false
        assertEquals(Res.string.login_firebase_init, viewModel.uiState.value.firebaseStatus)

        viewModel.onFirebaseInitialized(ready = true)
        assertEquals(Res.string.login_offline, viewModel.uiState.value.firebaseStatus)

        online.value = true
        assertNull(viewModel.uiState.value.firebaseStatus)
    }

    @Test
    fun `an existing session is restored and the firebase status shown`() {
        repository = FakeAuthRepository(FakeAuthUser(emailVerified = false))
        val viewModel = createViewModel()

        viewModel.onFirebaseInitialized(ready = true)

        val state = viewModel.uiState.value
        assertEquals("uid-1", state.user?.uid)
        assertFalse(state.emailVerified)
        assertNull(state.firebaseStatus)
        viewModel.onFirebaseInitialized(ready = false)
        assertEquals(Res.string.login_firebase_missing, viewModel.uiState.value.firebaseStatus)
    }

    @Test
    fun `a signed in user starts the session`() {
        val viewModel = createViewModel()
        assertNull(viewModel.uiState.value.user)

        viewModel.onSignedIn(FakeAuthUser(emailVerified = true))

        assertEquals("uid-1", viewModel.uiState.value.user?.uid)
        assertTrue(viewModel.uiState.value.emailVerified)
        assertEquals(false, viewModel.uiState.value.globalLogin)

        viewModel.onSignedIn(FakeAuthUser(), globalLogin = true)
        assertTrue(viewModel.uiState.value.globalLogin)
    }

    @Test
    fun `signing out keeps only the firebase status`() {
        repository = FakeAuthRepository(FakeAuthUser())
        val viewModel = createViewModel()
        viewModel.onFirebaseInitialized(ready = true)

        viewModel.signOut()

        assertEquals(SessionUiState(firebaseStatus = null), viewModel.uiState.value)
        assertEquals(1, repository.signOutCount)
    }

    @Test
    fun `refresh detects a confirmed e-mail address and resend reaches the repository`() {
        repository = FakeAuthRepository(FakeAuthUser(emailVerified = false))
        val viewModel = createViewModel()
        repository.refreshedUser = FakeAuthUser(emailVerified = true)

        viewModel.refreshEmailVerification()
        viewModel.resendVerificationEmail()

        assertTrue(viewModel.uiState.value.emailVerified)
        assertEquals(true, viewModel.uiState.value.user?.emailVerified)
        assertEquals(1, repository.resendCount)
    }

    @Test
    fun `the weak password notice lasts until dismissed`() {
        val viewModel = createViewModel()
        val hints = listOf(PasswordHint(UiText(Res.string.password_digit), met = false))

        viewModel.onSignedIn(FakeAuthUser(), weakPasswordHints = hints)
        assertEquals(hints, viewModel.uiState.value.weakPasswordHints)

        viewModel.dismissWeakPasswordNotice()
        assertTrue(viewModel.uiState.value.weakPasswordHints.isEmpty())
    }

    @Test
    fun `signing out drops the weak password notice`() {
        val viewModel = createViewModel()
        viewModel.onSignedIn(
            FakeAuthUser(),
            weakPasswordHints = listOf(PasswordHint(UiText(Res.string.password_digit), met = false)),
        )

        viewModel.signOut()

        assertTrue(viewModel.uiState.value.weakPasswordHints.isEmpty())
    }
}
