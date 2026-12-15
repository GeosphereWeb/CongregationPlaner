package de.geosphere.congregationplaner.auth.domain.usecase

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInOptions
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import dev.zacsweers.metro.Inject

/** Liest die mit dem angemeldeten Konto verknüpften Anmeldewege. */
@Inject
class LoadSignInOptionsUseCase(private val repository: FirebaseAuthRepository) {
    suspend operator fun invoke(): SignInOptions =
        SignInOptions(repository.signInMethods(), repository.isGoogleSignInAvailable())
}

/** Hängt Google an das angemeldete Konto; die UID bleibt gleich. */
@Inject
class LinkGoogleUseCase(private val repository: FirebaseAuthRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.linkGoogle()
}

/** Hängt E-Mail und Passwort an das angemeldete Konto, wenn das Passwort mit seiner Wiederholung übereinstimmt. */
@Inject
class LinkPasswordUseCase(private val repository: FirebaseAuthRepository) {
    suspend operator fun invoke(password: String, confirmation: String): Result<Unit> = when {
        password != confirmation -> Result.failure(AuthException.PasswordMismatch())
        // Firebase refuses to build a credential without a password.
        password.isBlank() -> Result.failure(AuthException.WeakPassword())
        else -> repository.linkPassword(password)
    }
}

/** Changes the password of the signed-in e-mail account; the new password must match its confirmation. */
@Inject
class ChangePasswordUseCase(private val repository: FirebaseAuthRepository) {
    suspend operator fun invoke(current: String, new: String, confirmation: String): Result<Unit> = when {
        new != confirmation -> Result.failure(AuthException.PasswordMismatch())
        current.isBlank() -> Result.failure(AuthException.WrongCurrentPassword())
        // Firebase refuses an empty password.
        new.isBlank() -> Result.failure(AuthException.WeakPassword())
        else -> repository.changePassword(current, new)
    }
}
