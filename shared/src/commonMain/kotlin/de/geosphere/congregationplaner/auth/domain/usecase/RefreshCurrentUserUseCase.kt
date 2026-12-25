package de.geosphere.congregationplaner.auth.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import dev.zacsweers.metro.Inject

/** Reloads the account, e.g. after the e-mail address was confirmed. */
@Inject
class RefreshCurrentUserUseCase(private val repository: FirebaseAuthRepository) {
    suspend operator fun invoke(): FirebaseUser? = repository.refreshCurrentUser()
}
