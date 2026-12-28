package de.geosphere.congregationplaner.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_failed
import congregationplaner.shared.generated.resources.login_registered_message
import de.geosphere.congregationplaner.auth.domain.model.Registration
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.auth.domain.usecase.RegisterUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.SignInUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.SignInWithGoogleUseCase
import de.geosphere.congregationplaner.presentation.text.UiText
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER,
}

data class LoginForm(
    val email: String = "",
    val emailConfirmation: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    val firstName: String = "",
    val lastName: String = "",
)

/** Inputs and messages of the sign-in; [signedInUser] reports a successful sign-in to the session. */
data class LoginUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    /** Global admins sign in without a congregation (ADR-0013). */
    val globalLogin: Boolean = false,
    val form: LoginForm = LoginForm(),
    val errorMessage: UiText? = null,
    val infoMessage: UiText? = null,
    val isBusy: Boolean = false,
    val signedInUser: FirebaseUser? = null,
    /** The rules the password of an e-mail sign-in misses; the session shows them as a notice. */
    val weakPasswordHints: List<PasswordHint> = emptyList(),
) {
    val isLogin: Boolean get() = mode == AuthMode.LOGIN

    /** Registering requires first and last name. */
    val hasRequiredNames: Boolean get() = isLogin || (form.firstName.isNotBlank() && form.lastName.isNotBlank())

    /** The checklist for a new password; signing in shows none. */
    val passwordHints: List<PasswordHint> get() = if (isLogin) emptyList() else passwordHints(form.password)

    /** While registering: the repeated password is filled in and matches. */
    val passwordConfirmed: Boolean
        get() = !isLogin && form.passwordConfirmation.isNotEmpty() && form.passwordConfirmation == form.password
}

@Inject
class LoginViewModel(
    private val signIn: SignInUseCase,
    private val register: RegisterUseCase,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = mutableUiState.asStateFlow()

    fun onFormChange(form: LoginForm) = mutableUiState.update { it.copy(form = form) }

    fun toggleMode() = mutableUiState.update {
        val mode = if (it.isLogin) AuthMode.REGISTER else AuthMode.LOGIN
        it.copy(mode = mode, errorMessage = null, infoMessage = null)
    }

    fun setGlobalLogin(global: Boolean) = mutableUiState.update { it.copy(globalLogin = global) }

    /** Signs in or creates the account, depending on [LoginUiState.mode]. */
    fun submit() {
        val state = startAction() ?: return
        val form = state.form
        viewModelScope.launch {
            if (state.isLogin) {
                signIn(form.email, form.password).fold(
                    { onSignedIn(it, passwordHints(form.password).filterNot(PasswordHint::met)) },
                    ::onFailure,
                )
            } else {
                register(form.toRegistration()).fold({ onRegistered() }, ::onFailure)
            }
        }
    }

    fun signInWithGoogle() {
        startAction() ?: return
        viewModelScope.launch { signInWithGoogleUseCase().fold(::onSignedIn, ::onFailure) }
    }

    /** The session has taken over the user; the sign-in starts from the beginning next time. */
    fun onSignInHandled() = mutableUiState.update { LoginUiState() }

    private fun startAction(): LoginUiState? {
        val state = mutableUiState.value
        if (state.isBusy) return null
        mutableUiState.update { it.copy(isBusy = true, errorMessage = null) }
        return state
    }

    private fun onSignedIn(user: FirebaseUser, weakPasswordHints: List<PasswordHint> = emptyList()) =
        mutableUiState.update {
            it.copy(signedInUser = user, form = LoginForm(), isBusy = false, weakPasswordHints = weakPasswordHints)
        }

    // Sign-in happens only after the e-mail address has been confirmed.
    private fun onRegistered() = mutableUiState.update {
        it.copy(mode = AuthMode.LOGIN, form = LoginForm(), infoMessage = REGISTERED_MESSAGE, isBusy = false)
    }

    private fun onFailure(exception: Throwable) = mutableUiState.update {
        it.copy(isBusy = false, errorMessage = exception.authMessage(Res.string.login_failed))
    }

    private companion object {
        val REGISTERED_MESSAGE = UiText(Res.string.login_registered_message)
    }
}

private fun LoginForm.toRegistration() =
    Registration(email, emailConfirmation, password, passwordConfirmation, firstName, lastName)
