package de.geosphere.congregationplaner.auth.data

import android.util.Log
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserInfo
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.GOOGLE
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.PASSWORD
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AndroidSignInLinkingTest {
    @Test
    fun `link failures map the firebase exceptions`() {
        assertIs<AuthException.GoogleAccountInUse>(linkFailure(mockk<FirebaseAuthUserCollisionException>()))
        assertIs<AuthException.RecentLoginRequired>(linkFailure(mockk<FirebaseAuthRecentLoginRequiredException>()))
        assertIs<AuthException.WeakPassword>(linkFailure(mockk<FirebaseAuthWeakPasswordException>()))
        assertIs<AuthException.LinkFailed>(linkFailure(IllegalStateException("x")))
        assertIs<AuthException.LinkFailed>(linkFailure(null))
    }

    @Test
    fun `a password link collision means the e-mail belongs to another account`() {
        assertIs<AuthException.EmailInUse>(passwordLinkFailure(mockk<FirebaseAuthUserCollisionException>()))
        assertIs<AuthException.WeakPassword>(passwordLinkFailure(mockk<FirebaseAuthWeakPasswordException>()))
        assertIs<AuthException.LinkFailed>(passwordLinkFailure(null))
    }

    @Test
    fun `a google sign in collision means the e-mail already has an account`() {
        assertIs<AuthException.AccountExistsForEmail>(googleSignInFailure(mockk<FirebaseAuthUserCollisionException>()))
        assertNull(googleSignInFailure(IllegalStateException("x")))
        assertNull(googleSignInFailure(null))
    }

    @Test
    fun `sign in methods come from the provider data after a reload`() = withAuth { auth ->
        val user = mockk<FirebaseUser>()
        every { auth.currentUser } returns user
        every { user.reload() } returns completed(mockk<Task<Void>>(), successful = true)
        every { user.providerData } returns listOf(provider("firebase"), provider("password"), provider("google.com"))

        assertEquals(setOf(PASSWORD, GOOGLE), FirebaseAuthPlatformService().signInMethods())

        every { auth.currentUser } returns null
        assertTrue(FirebaseAuthPlatformService().signInMethods().isEmpty())
    }

    @Test
    fun `link password without a signed in user fails`() = withAuth { auth ->
        every { auth.currentUser } returns null

        assertIs<AuthException.LinkFailed>(FirebaseAuthPlatformService().linkPassword("geheim1").exceptionOrNull())
    }

    @Test
    fun `link password links the account e-mail and maps a weak password`() = withAuth { auth ->
        val user = mockk<FirebaseUser>()
        val credential = mockk<AuthCredential>()
        val linkTask = mockk<Task<AuthResult>>()
        every { auth.currentUser } returns user
        every { user.email } returns "max@example.com"
        mockkStatic(EmailAuthProvider::class)
        try {
            every { EmailAuthProvider.getCredential("max@example.com", "geheim1") } returns credential
            every { user.linkWithCredential(credential) } returns completed(linkTask, successful = true)
            assertTrue(FirebaseAuthPlatformService().linkPassword("geheim1").isSuccess)

            every { user.linkWithCredential(credential) } returns completed(linkTask, successful = false)
            every { linkTask.exception } returns mockk<FirebaseAuthWeakPasswordException>()
            val weak = FirebaseAuthPlatformService().linkPassword("geheim1")
            assertIs<AuthException.WeakPassword>(weak.exceptionOrNull())
        } finally {
            unmockkStatic(EmailAuthProvider::class)
        }
    }

    @Test
    fun `link password without an account e-mail fails`() = withAuth { auth ->
        val user = mockk<FirebaseUser>()
        every { auth.currentUser } returns user
        every { user.email } returns null

        assertIs<AuthException.LinkFailed>(FirebaseAuthPlatformService().linkPassword("geheim1").exceptionOrNull())
    }

    private fun provider(id: String): UserInfo = mockk { every { providerId } returns id }

    private fun <T> completed(task: Task<T>, successful: Boolean): Task<T> {
        every { task.isSuccessful } returns successful
        every { task.addOnCompleteListener(any<OnCompleteListener<T>>()) } answers {
            firstArg<OnCompleteListener<T>>().onComplete(task)
            task
        }
        return task
    }

    private fun withAuth(block: suspend (FirebaseAuth) -> Unit) = runBlocking {
        val auth = mockk<FirebaseAuth>()
        mockkStatic(FirebaseAuth::class, Log::class)
        try {
            every { FirebaseAuth.getInstance() } returns auth
            every { Log.e(any(), any(), any<Throwable>()) } returns 0
            block(auth)
        } finally {
            unmockkStatic(FirebaseAuth::class, Log::class)
        }
    }
}
