package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.auth_error_account_exists
import congregationplaner.shared.generated.resources.auth_error_change_password
import congregationplaner.shared.generated.resources.auth_error_current_password
import congregationplaner.shared.generated.resources.auth_error_email_in_use
import congregationplaner.shared.generated.resources.auth_error_email_mismatch
import congregationplaner.shared.generated.resources.auth_error_google
import congregationplaner.shared.generated.resources.auth_error_google_in_use
import congregationplaner.shared.generated.resources.auth_error_link
import congregationplaner.shared.generated.resources.auth_error_name
import congregationplaner.shared.generated.resources.auth_error_password_mismatch
import congregationplaner.shared.generated.resources.auth_error_recent_login
import congregationplaner.shared.generated.resources.auth_error_registration
import congregationplaner.shared.generated.resources.auth_error_sign_in
import congregationplaner.shared.generated.resources.auth_error_weak_password
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import org.jetbrains.compose.resources.StringResource

/** The translated text of an auth error; other failures keep their message or get [fallback]. */
internal fun Throwable.authMessage(fallback: StringResource): UiText =
    if (this is AuthException) UiText(textRes()) else messageOr(fallback)

private fun AuthException.textRes(): StringResource = when (this) {
    is AuthException.SignInFailed -> Res.string.auth_error_sign_in
    is AuthException.RegistrationFailed -> Res.string.auth_error_registration
    is AuthException.MissingName -> Res.string.auth_error_name
    is AuthException.EmailMismatch -> Res.string.auth_error_email_mismatch
    is AuthException.PasswordMismatch -> Res.string.auth_error_password_mismatch
    is AuthException.GoogleSignInFailed -> Res.string.auth_error_google
    else -> accountTextRes()
}

/** Errors around linking accounts and changing the password. */
private fun AuthException.accountTextRes(): StringResource = when (this) {
    is AuthException.AccountExistsForEmail -> Res.string.auth_error_account_exists
    is AuthException.GoogleAccountInUse -> Res.string.auth_error_google_in_use
    is AuthException.RecentLoginRequired -> Res.string.auth_error_recent_login
    is AuthException.WeakPassword -> Res.string.auth_error_weak_password
    is AuthException.EmailInUse -> Res.string.auth_error_email_in_use
    is AuthException.LinkFailed -> Res.string.auth_error_link
    is AuthException.WrongCurrentPassword -> Res.string.auth_error_current_password
    else -> Res.string.auth_error_change_password
}
