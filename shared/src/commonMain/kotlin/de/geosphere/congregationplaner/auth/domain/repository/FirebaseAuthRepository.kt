package de.geosphere.congregationplaner.auth.domain.repository

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod

interface FirebaseUser {
    val uid: String
    val email: String?
    val displayName: String?
    val idToken: String?

    /** `true`, sobald die E-Mail-Adresse über den Link in der Bestätigungsmail bestätigt wurde. */
    val emailVerified: Boolean get() = false
}

interface FirebaseAuthRepository {
    suspend fun signInWithEmailAndPassword(email: String, password: String): FirebaseUser?

    /** Legt das Konto an; [displayName] („Vorname Nachname“) wird im Auth-Profil gespeichert. */
    suspend fun createUserWithEmailAndPassword(
        email: String,
        password: String,
        displayName: String? = null,
    ): FirebaseUser?

    /**
     * Meldet mit Google an; `null` bei Abbruch oder Fehler. Wirft [AuthException.AccountExistsForEmail], wenn es für
     * die Adresse schon ein Konto mit anderem Anmeldeweg gibt.
     */
    suspend fun signInWithGoogle(): FirebaseUser? = null
    fun isGoogleSignInAvailable(): Boolean = false
    suspend fun signOut()
    fun currentUserId(): String?
    fun currentUser(): FirebaseUser? = null
    fun currentUserIdToken(): String? = null

    /** Liest das Konto neu und holt einen frischen Token, z. B. nachdem die E-Mail-Adresse bestätigt wurde. */
    suspend fun refreshCurrentUser(): FirebaseUser? = currentUser()

    /** Schickt die Bestätigungsmail erneut; `false`, wenn das nicht möglich war. */
    suspend fun resendVerificationEmail(): Boolean = false
    fun isSignedIn(): Boolean

    /** Die mit dem angemeldeten Konto verknüpften Anmeldewege. */
    suspend fun signInMethods(): Set<SignInMethod> = emptySet()

    /** Hängt Google an das angemeldete Konto; Fehler als [AuthException]. */
    suspend fun linkGoogle(): Result<Unit> = Result.failure(AuthException.LinkFailed())

    /** Hängt E-Mail (die des Kontos) und [password] an das angemeldete Konto; Fehler als [AuthException]. */
    suspend fun linkPassword(password: String): Result<Unit> = Result.failure(AuthException.LinkFailed())

    /**
     * Sets [newPassword] for the signed-in e-mail account after confirming [currentPassword]; fails with
     * [AuthException.WrongCurrentPassword] when that does not match.
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        Result.failure(AuthException.PasswordChangeFailed())
}
