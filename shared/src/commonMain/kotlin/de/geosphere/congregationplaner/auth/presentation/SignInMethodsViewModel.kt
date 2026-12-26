package de.geosphere.congregationplaner.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.google_linked
import congregationplaner.shared.generated.resources.link_failed
import congregationplaner.shared.generated.resources.method_google
import congregationplaner.shared.generated.resources.method_linked
import congregationplaner.shared.generated.resources.method_not_linked
import congregationplaner.shared.generated.resources.method_password
import congregationplaner.shared.generated.resources.methods_load_failed
import congregationplaner.shared.generated.resources.password_is_changed
import congregationplaner.shared.generated.resources.password_is_set
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod
import de.geosphere.congregationplaner.auth.domain.model.SignInOptions
import de.geosphere.congregationplaner.auth.domain.usecase.ChangePasswordUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.LinkGoogleUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.LinkPasswordUseCase
import de.geosphere.congregationplaner.auth.domain.usecase.LoadSignInOptionsUseCase
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** One line of the "sign-in" tab: a sign-in method and whether it is linked. */
data class SignInMethodRow(
    val method: SignInMethod,
    val label: StringResource,
    val linked: Boolean,
    val status: StringResource = if (linked) Res.string.method_linked else Res.string.method_not_linked,
)

/** The "sign-in" tab: [options] is `null` until loaded. */
data class SignInMethodsUiState(
    val options: SignInOptions? = null,
    val currentPassword: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    val isBusy: Boolean = false,
    val message: UiText? = null,
    val isError: Boolean = false,
) {
    val canLinkGoogle: Boolean
        get() = options != null && options.googleAvailable && SignInMethod.GOOGLE !in options.linked

    // Linking needs the platform's Google sign-in (Android); the desktop only shows the methods.
    val canSetPassword: Boolean
        get() = options != null && options.googleAvailable && SignInMethod.PASSWORD !in options.linked
    val canChangePassword: Boolean
        get() = options != null && SignInMethod.PASSWORD in options.linked

    val passwordHints: List<PasswordHint> get() = passwordHints(password)

    /** The repeated password is filled in and matches. */
    val passwordConfirmed: Boolean get() = passwordConfirmation.isNotEmpty() && passwordConfirmation == password

    // Display order (Google first); the enum order stays unchanged.
    val rows: List<SignInMethodRow>
        get() = options?.let { loaded ->
            listOf(SignInMethod.GOOGLE, SignInMethod.PASSWORD).map { method ->
                SignInMethodRow(method, method.label, method in loaded.linked)
            }
        }.orEmpty()
}

val SignInMethod.label: StringResource
    get() = when (this) {
        SignInMethod.PASSWORD -> Res.string.method_password
        SignInMethod.GOOGLE -> Res.string.method_google
    }

@Inject
class SignInMethodsViewModel(
    private val loadOptions: LoadSignInOptionsUseCase,
    private val linkGoogleAccount: LinkGoogleUseCase,
    private val linkPasswordAccount: LinkPasswordUseCase,
    private val changePasswordOfAccount: ChangePasswordUseCase,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(SignInMethodsUiState())
    val uiState = mutableUiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            val options = loadedOptions()
            mutableUiState.update {
                if (options == null) {
                    it.copy(options = null, message = UiText(Res.string.methods_load_failed), isError = true)
                } else {
                    it.copy(options = options)
                }
            }
        }
    }

    // A signed-in account always has a method; none means the lookup failed (offline, expired token).
    private suspend fun loadedOptions(): SignInOptions? = loadOptions().takeIf { it.linked.isNotEmpty() }

    fun onCurrentPasswordChange(password: String) =
        mutableUiState.update { it.copy(currentPassword = password, message = null) }

    fun onPasswordChange(password: String) = mutableUiState.update { it.copy(password = password, message = null) }

    fun onConfirmationChange(confirmation: String) =
        mutableUiState.update { it.copy(passwordConfirmation = confirmation, message = null) }

    fun linkGoogle() = run(success = Res.string.google_linked) { linkGoogleAccount() }

    fun setPassword() {
        val state = mutableUiState.value
        run(success = Res.string.password_is_set, clearFields = true) {
            linkPasswordAccount(state.password, state.passwordConfirmation)
        }
    }

    fun changePassword() {
        val state = mutableUiState.value
        run(success = Res.string.password_is_changed, clearFields = true) {
            changePasswordOfAccount(state.currentPassword, state.password, state.passwordConfirmation)
        }
    }

    private fun run(success: StringResource, clearFields: Boolean = false, action: suspend () -> Result<Unit>) {
        if (mutableUiState.value.isBusy) return
        mutableUiState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val result = try {
                action()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: AuthException) {
                Result.failure(exception)
            } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
                // An unexpected platform error must not leave the tab busy.
                Result.failure(AuthException.LinkFailed(exception))
            }
            val options = (if (result.isSuccess) loadedOptions() else null) ?: mutableUiState.value.options
            mutableUiState.update { state ->
                val cleared = if (result.isSuccess &&
                    clearFields
                ) {
                    state.copy(currentPassword = "", password = "", passwordConfirmation = "")
                } else {
                    state
                }
                cleared.copy(
                    options = options,
                    isBusy = false,
                    message = result.fold({ UiText(success) }, { it.messageOr(Res.string.link_failed) }),
                    isError = result.isFailure,
                )
            }
        }
    }
}
