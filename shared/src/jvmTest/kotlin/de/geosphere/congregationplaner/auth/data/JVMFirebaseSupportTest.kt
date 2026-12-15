package de.geosphere.congregationplaner.auth.data

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JVMFirebaseSupportTest {
    @Test
    fun `desktop platform support is ready when api key is configured`() {
        val previousValue = System.getProperty("FIREBASE_WEB_API_KEY")
        val previousDotValue = System.getProperty("firebase.webApiKey")

        try {
            System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")
            System.clearProperty("firebase.webApiKey")

            val support = FirebasePlatformSupport()
            support.initialize()

            assertTrue(support.isReady())
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousValue)
            restoreSystemProperty("firebase.webApiKey", previousDotValue)
        }
    }

    @Test
    fun `desktop platform support stays unready when api key is missing`() {
        assertFalse(isDesktopFirebaseReady(null))
    }

    @Test
    fun `desktop platform initialization reports missing config and emulator fallback`() {
        val messages = mutableListOf<String>()

        initializeDesktopFirebase(
            projectId = null,
            apiKey = " ",
            emulatorHost = null,
            logError = messages::add,
        )

        assertEquals(1, messages.size)
        assertTrue(messages.single().contains("127.0.0.1:9099"))
    }

    @Test
    fun `desktop platform initialization accepts either project id or api key`() {
        val messages = mutableListOf<String>()

        initializeDesktopFirebase("project-id", null, "emulator:9099", messages::add)
        initializeDesktopFirebase(null, "api-key", "emulator:9099", messages::add)

        assertTrue(messages.isEmpty())
    }

    @Test
    fun `firebase auth manager delegates to injected platform service`() = runBlocking<Unit> {
        val previousFactory = firebaseAuthPlatformServiceFactory
        val expectedUser = object : FirebaseUser {
            override val uid: String = "manager-user"
            override val email: String? = "manager@example.com"
            override val displayName: String? = "Manager User"
            override val idToken: String? = "manager-token"
        }
        val repository = object : FirebaseAuthRepository {
            override suspend fun signInWithEmailAndPassword(email: String, password: String): FirebaseUser? =
                expectedUser
            override suspend fun createUserWithEmailAndPassword(
                email: String,
                password: String,
                displayName: String?,
            ): FirebaseUser? = expectedUser
            override suspend fun signOut() = Unit
            override fun currentUserId(): String? = "manager-user"
            override fun isSignedIn(): Boolean = true
            override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
                Result.failure(AuthException.WrongCurrentPassword())
        }

        try {
            firebaseAuthPlatformServiceFactory = { repository }
            val signedIn = FirebaseAuthManager.signInWithEmailAndPassword("mail@example.com", "pw")
            val created = FirebaseAuthManager.createUserWithEmailAndPassword("mail@example.com", "pw")

            assertEquals("manager-user", signedIn?.uid)
            assertEquals("manager-user", created?.uid)
            assertNull(FirebaseAuthManager.signInWithGoogle())
            assertFalse(FirebaseAuthManager.isGoogleSignInAvailable())
            assertEquals("manager-user", FirebaseAuthManager.currentUserId())
            assertTrue(FirebaseAuthManager.isSignedIn())

            FirebaseAuthManager.signOut()
            assertTrue(FirebaseAuthManager.isSignedIn())
            assertIs<AuthException.WrongCurrentPassword>(
                FirebaseAuthManager.changePassword("alt", "Neu-Passwort1").exceptionOrNull(),
            )
        } finally {
            firebaseAuthPlatformServiceFactory = previousFactory
        }
    }

    @Test
    fun `desktop auth service starts unauthenticated`() = runBlocking {
        val service = FirebaseAuthPlatformService()
        assertNull(service.currentUserId())
        assertFalse(service.isSignedIn())

        service.signOut()

        assertNull(service.currentUserId())
        assertFalse(service.isSignedIn())
    }

    private fun restoreSystemProperty(key: String, previousValue: String?) {
        if (previousValue == null) {
            System.clearProperty(key)
        } else {
            System.setProperty(key, previousValue)
        }
    }
}
