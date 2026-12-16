package de.geosphere.congregationplaner.auth.presentation

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.GOOGLE
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.PASSWORD
import de.geosphere.congregationplaner.auth.domain.usecase.ChangePasswordUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.LinkGoogleUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.LinkPasswordUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.LoadSignInOptionsUseCase
import de.geosphere.congregationplaner.auth.testing.FakeAuthRepository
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SignInMethodsViewModelTest {
    private val repository = FakeAuthRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = SignInMethodsViewModel(
        LoadSignInOptionsUseCase(repository),
        LinkGoogleUseCase(repository),
        LinkPasswordUseCase(repository),
        ChangePasswordUseCase(repository),
    ).also { it.load() }

    @Test
    fun `load shows the linked methods`() {
        repository.methods = setOf(PASSWORD, GOOGLE)

        assertEquals(setOf(PASSWORD, GOOGLE), viewModel().uiState.value.options?.linked)
    }

    @Test
    fun `rows list every method with its label and link state`() {
        repository.methods = setOf(GOOGLE)
        assertTrue(SignInMethodsUiState().rows.isEmpty())

        assertEquals(
            listOf(
                SignInMethodRow(GOOGLE, "Google", linked = true, status = "verknüpft"),
                SignInMethodRow(PASSWORD, "E-Mail und Passwort", linked = false, status = "nicht verknüpft"),
            ),
            viewModel().uiState.value.rows,
        )
    }

    @Test
    fun `google can be linked only when available and not linked yet`() {
        repository.methods = setOf(PASSWORD)
        assertFalse(viewModel().uiState.value.canLinkGoogle)

        repository.googleAvailable = true
        assertTrue(viewModel().uiState.value.canLinkGoogle)

        repository.methods = setOf(PASSWORD, GOOGLE)
        assertFalse(viewModel().uiState.value.canLinkGoogle)
    }

    @Test
    fun `password can be set only without a password`() {
        repository.googleAvailable = true
        repository.methods = setOf(GOOGLE)
        assertTrue(viewModel().uiState.value.canSetPassword)

        repository.methods = setOf(PASSWORD, GOOGLE)
        assertFalse(viewModel().uiState.value.canSetPassword)
    }

    @Test
    fun `linking google reloads the methods and reports success`() {
        repository.methods = setOf(PASSWORD)
        repository.googleAvailable = true
        val viewModel = viewModel()
        repository.methods = setOf(PASSWORD, GOOGLE)

        viewModel.linkGoogle()

        val state = viewModel.uiState.value
        assertEquals(setOf(PASSWORD, GOOGLE), state.options?.linked)
        assertEquals("Google ist jetzt mit deinem Konto verknüpft.", state.message)
        assertFalse(state.isError)
        assertFalse(state.isBusy)
    }

    @Test
    fun `a cancelled google link reports a failure and is no longer busy`() {
        repository.linkGoogleResult = Result.failure(AuthException.LinkFailed())
        val viewModel = viewModel()

        viewModel.linkGoogle()

        assertEquals("Verknüpfen fehlgeschlagen.", viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.isError)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `an unexpected error while linking is shown and the tab is no longer busy`() {
        repository.linkGoogleError = IllegalArgumentException("boom")
        val viewModel = viewModel()

        viewModel.linkGoogle()

        assertEquals("Verknüpfen fehlgeschlagen.", viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.isError)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `no linked methods means the methods could not be loaded`() {
        repository.methods = emptySet()
        repository.googleAvailable = true

        val state = viewModel().uiState.value

        assertEquals("Die Anmeldewege konnten nicht geladen werden.", state.message)
        assertTrue(state.isError)
        assertFalse(state.canSetPassword)
        assertFalse(state.canLinkGoogle)
        assertTrue(state.rows.isEmpty())
    }

    @Test
    fun `a password can only be set where linking is available`() {
        repository.methods = setOf(GOOGLE)
        repository.googleAvailable = false

        assertFalse(viewModel().uiState.value.canSetPassword)
    }

    @Test
    fun `an account conflict is shown as error`() {
        repository.linkGoogleResult = Result.failure(AuthException.GoogleAccountInUse())
        val viewModel = viewModel()

        viewModel.linkGoogle()

        assertEquals(AuthException.GoogleAccountInUse().message, viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.isError)
    }

    @Test
    fun `setting a password clears the fields after success`() {
        repository.googleAvailable = true
        repository.methods = setOf(GOOGLE)
        val viewModel = viewModel()
        viewModel.onPasswordChange("geheim1")
        viewModel.onConfirmationChange("geheim1")
        repository.methods = setOf(PASSWORD, GOOGLE)

        viewModel.setPassword()

        val state = viewModel.uiState.value
        assertEquals(listOf("geheim1"), repository.linkedPasswords)
        assertEquals("", state.password)
        assertEquals("", state.passwordConfirmation)
        assertEquals("Das Passwort ist jetzt festgelegt.", state.message)
        assertFalse(state.canSetPassword)
    }

    @Test
    fun `a wrong confirmation keeps the fields and shows the error`() {
        repository.methods = setOf(GOOGLE)
        val viewModel = viewModel()
        viewModel.onPasswordChange("geheim1")
        viewModel.onConfirmationChange("geheim2")

        viewModel.setPassword()

        assertEquals("geheim1", viewModel.uiState.value.password)
        assertEquals(AuthException.PasswordMismatch().message, viewModel.uiState.value.message)
        assertTrue(repository.linkedPasswords.isEmpty())
    }

    @Test
    fun `the password can be changed only when the e-mail method is linked`() {
        repository.methods = setOf(GOOGLE)
        assertFalse(viewModel().uiState.value.canChangePassword)

        repository.methods = setOf(PASSWORD, GOOGLE)
        assertTrue(viewModel().uiState.value.canChangePassword)
    }

    @Test
    fun `the new password shows its hints`() {
        repository.methods = setOf(PASSWORD)
        val viewModel = viewModel()

        viewModel.onPasswordChange("abc")

        assertEquals(passwordHints("abc"), viewModel.uiState.value.passwordHints)
    }

    @Test
    fun `changing the password sends all three fields and clears them`() {
        repository.methods = setOf(PASSWORD)
        val viewModel = viewModel()
        viewModel.onCurrentPasswordChange("alt")
        viewModel.onPasswordChange("Neu-Passwort1")
        viewModel.onConfirmationChange("Neu-Passwort1")

        viewModel.changePassword()

        assertEquals(listOf("alt" to "Neu-Passwort1"), repository.passwordChanges)
        val state = viewModel.uiState.value
        assertEquals("Dein Passwort ist geändert.", state.message)
        assertFalse(state.isError)
        assertEquals(Triple("", "", ""), Triple(state.currentPassword, state.password, state.passwordConfirmation))
    }

    @Test
    fun `a wrong current password is shown as an error and keeps the fields`() {
        repository.methods = setOf(PASSWORD)
        repository.changePasswordResult = Result.failure(AuthException.WrongCurrentPassword())
        val viewModel = viewModel()
        viewModel.onCurrentPasswordChange("falsch")
        viewModel.onPasswordChange("Neu-Passwort1")
        viewModel.onConfirmationChange("Neu-Passwort1")

        viewModel.changePassword()

        val state = viewModel.uiState.value
        assertEquals("Das bisherige Passwort stimmt nicht.", state.message)
        assertTrue(state.isError)
        assertEquals("falsch", state.currentPassword)
    }

    @Test
    fun `the repeated password counts as confirmed only when it matches`() {
        assertFalse(SignInMethodsUiState().passwordConfirmed)
        assertFalse(SignInMethodsUiState(password = "geheim", passwordConfirmation = "gehei").passwordConfirmed)
        assertTrue(SignInMethodsUiState(password = "geheim", passwordConfirmation = "geheim").passwordConfirmed)
    }
}
