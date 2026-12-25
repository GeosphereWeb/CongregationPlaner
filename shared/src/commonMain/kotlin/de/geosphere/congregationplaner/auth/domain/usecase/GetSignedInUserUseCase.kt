package de.geosphere.congregationplaner.auth.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import dev.zacsweers.metro.Inject

/** The user who is still signed in, e.g. after a restart; a session without a user is ended. */
@Inject
class GetSignedInUserUseCase(private val repository: FirebaseAuthRepository) {
    suspend operator fun invoke(): FirebaseUser? {
        if (!repository.isSignedIn()) return null
        return repository.currentUser() ?: run {
            repository.signOut()
            null
        }
    }
}
