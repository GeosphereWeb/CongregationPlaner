package de.geosphere.congregationplaner.auth.data

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser

actual fun createFirebaseAuthPlatformService(): FirebaseAuthRepository = FirebaseAuthPlatformService()

class FirebaseAuthPlatformService : FirebaseAuthRepository {
    override suspend fun signInWithEmailAndPassword(email: String, password: String): FirebaseUser? {
        // iOS implementation still missing — placeholder (no exception)
        return null
    }

    override suspend fun createUserWithEmailAndPassword(
        email: String,
        password: String,
        displayName: String?,
    ): FirebaseUser? {
        // Placeholder
        return null
    }

    override suspend fun signOut() {
        // Placeholder: nothing to do
    }

    override fun currentUserId(): String? {
        // Placeholder
        return null
    }

    override fun isSignedIn(): Boolean {
        // Placeholder
        return false
    }
}
