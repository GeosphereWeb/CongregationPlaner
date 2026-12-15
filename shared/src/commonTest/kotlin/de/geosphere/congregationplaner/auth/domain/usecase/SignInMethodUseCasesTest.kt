package de.geosphere.congregationplaner.auth.domain.usecase

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.GOOGLE
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.PASSWORD
import de.geosphere.congregationplaner.auth.domain.model.SignInOptions
import de.geosphere.congregationplaner.auth.domain.model.signInMethodsOf
import de.geosphere.congregationplaner.auth.testing.FakeAuthRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SignInMethodUseCasesTest {
    private val repository = FakeAuthRepository()

    @Test
    fun `sign in methods map the firebase provider ids`() {
        assertEquals(setOf(PASSWORD, GOOGLE), signInMethodsOf(listOf("password", "google.com", "firebase")))
        assertTrue(signInMethodsOf(emptyList()).isEmpty())
    }

    @Test
    fun `options combine linked methods and google availability`() = runBlocking<Unit> {
        repository.methods = setOf(PASSWORD)
        repository.googleAvailable = true

        assertEquals(SignInOptions(setOf(PASSWORD), googleAvailable = true), LoadSignInOptionsUseCase(repository)())
    }

    @Test
    fun `link password rejects a different confirmation`() = runBlocking<Unit> {
        val result = LinkPasswordUseCase(repository)("geheim1", "geheim2")

        assertIs<AuthException.PasswordMismatch>(result.exceptionOrNull())
        assertTrue(repository.linkedPasswords.isEmpty())
    }

    @Test
    fun `link password rejects an empty password without calling the repository`() = runBlocking<Unit> {
        assertIs<AuthException.WeakPassword>(LinkPasswordUseCase(repository)("", "").exceptionOrNull())
        assertIs<AuthException.WeakPassword>(LinkPasswordUseCase(repository)("   ", "   ").exceptionOrNull())
        assertTrue(repository.linkedPasswords.isEmpty())
    }

    @Test
    fun `link password passes the password to the repository`() = runBlocking<Unit> {
        LinkPasswordUseCase(repository)("geheim1", "geheim1").getOrThrow()

        assertEquals(listOf("geheim1"), repository.linkedPasswords)
    }

    @Test
    fun `link password keeps the repository error`() = runBlocking<Unit> {
        repository.linkPasswordResult = Result.failure(AuthException.WeakPassword())

        assertIs<AuthException.WeakPassword>(LinkPasswordUseCase(repository)("abc", "abc").exceptionOrNull())
    }

    @Test
    fun `link google keeps the repository error`() = runBlocking<Unit> {
        repository.linkGoogleResult = Result.failure(AuthException.GoogleAccountInUse())

        assertIs<AuthException.GoogleAccountInUse>(LinkGoogleUseCase(repository)().exceptionOrNull())
    }

    @Test
    fun `change password rejects a different confirmation`() = runBlocking<Unit> {
        val result = ChangePasswordUseCase(repository)("alt", "Neu-Passwort1", "Neu-Passwort2")

        assertIs<AuthException.PasswordMismatch>(result.exceptionOrNull())
        assertTrue(repository.passwordChanges.isEmpty())
    }

    @Test
    fun `change password needs the current password`() = runBlocking<Unit> {
        val result = ChangePasswordUseCase(repository)(" ", "Neu-Passwort1", "Neu-Passwort1")

        assertIs<AuthException.WrongCurrentPassword>(result.exceptionOrNull())
        assertTrue(repository.passwordChanges.isEmpty())
    }

    @Test
    fun `change password needs a new password`() = runBlocking<Unit> {
        val result = ChangePasswordUseCase(repository)("alt", "", "")

        assertIs<AuthException.WeakPassword>(result.exceptionOrNull())
        assertTrue(repository.passwordChanges.isEmpty())
    }

    @Test
    fun `change password passes both passwords to the repository`() = runBlocking<Unit> {
        val result = ChangePasswordUseCase(repository)("alt", "Neu-Passwort1", "Neu-Passwort1")

        assertTrue(result.isSuccess)
        assertEquals(listOf("alt" to "Neu-Passwort1"), repository.passwordChanges)
    }

    @Test
    fun `change password passes a repository failure through`() = runBlocking<Unit> {
        repository.changePasswordResult = Result.failure(AuthException.WrongCurrentPassword())

        val result = ChangePasswordUseCase(repository)("falsch", "Neu-Passwort1", "Neu-Passwort1")

        assertIs<AuthException.WrongCurrentPassword>(result.exceptionOrNull())
    }
}
