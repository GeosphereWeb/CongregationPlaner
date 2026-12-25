package de.geosphere.congregationplaner.auth.domain.repository

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod

interface FirebaseUser {
    val uid: String
    val email: String?
    val displayName: String?
    val idToken: String?

    /** `true` as soon as the e-mail address has been confirmed via the link in the confirmation mail. */
    val emailVerified: Boolean get() = false
}

interface FirebaseAuthRepository {
    suspend fun signInWithEmailAndPassword(email: String, password: String): FirebaseUser?

    /** Creates the account; [displayName] ("first name last name") is stored in the auth profile. */
    suspend fun createUserWithEmailAndPassword(
        email: String,
        password: String,
        displayName: String? = null,
    ): FirebaseUser?

    /**
     * Signs in with Google; `null` on cancel or error. Throws [AuthException.AccountExistsForEmail] if there is already
     * an account with another sign-in method for the address.
     */
    suspend fun signInWithGoogle(): FirebaseUser? = null
    fun isGoogleSignInAvailable(): Boolean = false
    suspend fun signOut()
    fun currentUserId(): String?
    fun currentUser(): FirebaseUser? = null
    fun currentUserIdToken(): String? = null

    /** Reloads the account and fetches a fresh token, e.g. after the e-mail address was confirmed. */
    suspend fun refreshCurrentUser(): FirebaseUser? = currentUser()

    /** Sends the confirmation mail again; `false` if that was not possible. */
    suspend fun resendVerificationEmail(): Boolean = false
    fun isSignedIn(): Boolean

    /** The sign-in methods linked to the signed-in account. */
    suspend fun signInMethods(): Set<SignInMethod> = emptySet()

    /** Attaches Google to the signed-in account; errors as [AuthException]. */
    suspend fun linkGoogle(): Result<Unit> = Result.failure(AuthException.LinkFailed())

    /** Attaches e-mail (the account's) and [password] to the signed-in account; errors as [AuthException]. */
    suspend fun linkPassword(password: String): Result<Unit> = Result.failure(AuthException.LinkFailed())

    /**
     * Sets [newPassword] for the signed-in e-mail account after confirming [currentPassword]; fails with
     * [AuthException.WrongCurrentPassword] when that does not match.
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        Result.failure(AuthException.PasswordChangeFailed())
}
