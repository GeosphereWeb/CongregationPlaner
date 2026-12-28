package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.auth_error_google
import congregationplaner.shared.generated.resources.auth_error_password_mismatch
import congregationplaner.shared.generated.resources.auth_error_sign_in
import congregationplaner.shared.generated.resources.password_min_missing
import de.geosphere.congregationplaner.auth.domain.usecase.RegisterUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.SignInUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.SignInWithGoogleUseCase
import de.geosphere.congregationplaner.auth.testing.FakeAuthRepository
import de.geosphere.congregationplaner.auth.testing.FakeAuthUser
import de.geosphere.congregationplaner.presentation.text.UiText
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val registrationForm = LoginForm(
        email = "max@example.com",
        emailConfirmation = "max@example.com",
        password = "geheim",
        passwordConfirmation = "geheim",
        firstName = "Max",
        lastName = "Muster",
    )

    private val repository = FakeAuthRepository()
    private lateinit var viewModel: LoginViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = LoginViewModel(
            SignInUseCase(repository),
            RegisterUseCase(repository),
            SignInWithGoogleUseCase(repository),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.uiState.value

    @Test
    fun `signing in clears the credentials and reports the user`() {
        viewModel.onFormChange(LoginForm(email = " max@example.com ", password = "pw"))

        viewModel.submit()

        assertNotNull(state.signedInUser)
        assertEquals(LoginForm(), state.form)
        assertFalse(state.isBusy)
        assertEquals(listOf("max@example.com" to "pw"), repository.signIns)
    }

    @Test
    fun `a handled sign in starts the login from scratch`() {
        viewModel.setGlobalLogin(true)
        viewModel.submit()

        viewModel.onSignInHandled()

        assertEquals(LoginUiState(), state)
    }

    @Test
    fun `a failed login shows the message`() {
        repository.signInResult = null

        viewModel.submit()

        assertNull(state.signedInUser)
        assertEquals(UiText(Res.string.auth_error_sign_in), state.errorMessage)
    }

    @Test
    fun `registration returns to the login with a hint and needs both names`() {
        viewModel.toggleMode()
        assertEquals(AuthMode.REGISTER, state.mode)
        assertFalse(state.hasRequiredNames)

        viewModel.onFormChange(registrationForm)
        assertTrue(state.hasRequiredNames)
        viewModel.submit()

        assertEquals(AuthMode.LOGIN, state.mode)
        assertNull(state.signedInUser)
        assertEquals(LoginForm(), state.form)
        assertNotNull(state.infoMessage)
        assertEquals("Max Muster", repository.registrations.single().third)
    }

    @Test
    fun `registration with a differing password repetition keeps the form and shows the message`() {
        viewModel.toggleMode()
        val form = registrationForm.copy(passwordConfirmation = "geheim2")
        viewModel.onFormChange(form)

        viewModel.submit()

        assertEquals(AuthMode.REGISTER, state.mode)
        assertEquals(form, state.form)
        assertEquals(UiText(Res.string.auth_error_password_mismatch), state.errorMessage)
        assertTrue(repository.registrations.isEmpty())
    }

    @Test
    fun `toggling the mode clears messages`() {
        repository.signInResult = null
        viewModel.submit()

        viewModel.toggleMode()

        assertNull(state.errorMessage)
    }

    @Test
    fun `google sign in and global login`() {
        viewModel.signInWithGoogle()
        assertEquals(UiText(Res.string.auth_error_google), state.errorMessage)

        viewModel.setGlobalLogin(true)
        assertTrue(state.globalLogin)
        viewModel.setGlobalLogin(false)
        assertFalse(state.globalLogin)

        repository.googleResult = FakeAuthUser(uid = "g")
        viewModel.signInWithGoogle()
        assertEquals("g", state.signedInUser?.uid)
    }

    @Test
    fun `registering shows the hints of the typed password`() {
        viewModel.toggleMode()
        viewModel.onFormChange(registrationForm)

        assertEquals(passwordHints("geheim"), state.passwordHints)
    }

    @Test
    fun `signing in shows no password hints`() {
        viewModel.onFormChange(LoginForm(email = "max@example.com", password = "geheim"))

        assertTrue(state.passwordHints.isEmpty())
    }

    @Test
    fun `signing in with a weak password reports what it misses`() {
        viewModel.onFormChange(LoginForm(email = "max@example.com", password = "abc"))

        viewModel.submit()

        assertTrue(state.weakPasswordHints.isNotEmpty())
        assertTrue(state.weakPasswordHints.none { it.met })
        assertEquals(UiText(Res.string.password_min_missing, listOf(10, 7)), state.weakPasswordHints.first().text)
    }

    @Test
    fun `signing in with a strong password reports nothing`() {
        viewModel.onFormChange(LoginForm(email = "max@example.com", password = "Abcdef1!xy"))

        viewModel.submit()

        assertTrue(state.weakPasswordHints.isEmpty())
    }

    @Test
    fun `signing in with google reports no password hints`() {
        repository.googleResult = FakeAuthUser(uid = "g")

        viewModel.signInWithGoogle()

        assertNotNull(state.signedInUser)
        assertTrue(state.weakPasswordHints.isEmpty())
    }

    @Test
    fun `the repeated password counts as confirmed only when it matches while registering`() {
        fun register(password: String, confirmation: String) =
            LoginUiState(AuthMode.REGISTER, form = LoginForm(password = password, passwordConfirmation = confirmation))

        assertFalse(register("", "").passwordConfirmed)
        assertFalse(register("geheim", "gehei").passwordConfirmed)
        assertTrue(register("geheim", "geheim").passwordConfirmed)
        assertFalse(register("geheim", "geheim").copy(mode = AuthMode.LOGIN).passwordConfirmed)
    }
}
