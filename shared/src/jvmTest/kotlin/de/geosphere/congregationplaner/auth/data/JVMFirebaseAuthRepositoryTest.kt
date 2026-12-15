package de.geosphere.congregationplaner.auth.data

import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.GOOGLE
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.PASSWORD
import de.geosphere.congregationplaner.firestore.cachedQuery
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JVMFirebaseAuthRepositoryTest {
    @Test
    fun `desktop sign in maps successful auth response into FirebaseUser`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        val previousHost = System.getProperty("FIREBASE_AUTH_EMULATOR_HOST")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")
        System.setProperty("FIREBASE_AUTH_EMULATOR_HOST", "localhost:9099")

        try {
            var requestUrl: String? = null
            val connection = mockConnection(
                200,
                """{"localId":"svc-user","email":"svc@example.com","displayName":"Svc User","idToken":"svc-token"}""",
            )

            val service = FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { url ->
                requestUrl = url
                connection
            }
            val user = service.signInWithEmailAndPassword("svc@example.com", "secret")

            assertEquals(
                "http://localhost:9099/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=desktop-test-key",
                requestUrl,
            )
            assertEquals("svc-user", user?.uid)
            assertEquals("svc@example.com", user?.email)
            assertEquals("Svc User", user?.displayName)
            assertEquals("svc-token", user?.idToken)
            assertTrue(service.isSignedIn())
            assertEquals("svc-user", service.currentUserId())
            assertEquals("svc-token", service.currentUserIdToken())
            assertEquals("svc-user", service.currentUser()?.uid)
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
            restoreSystemProperty("FIREBASE_AUTH_EMULATOR_HOST", previousHost)
        }
    }

    @Test
    fun `desktop sign out clears the firestore cache`() = runBlocking {
        var reads = 0
        val query = cachedQuery("signOutTest") { ++reads }
        assertEquals(1, query.first())

        FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
        }) { error("no request expected") }.signOut()

        assertEquals(2, query.first())
    }

    @Test
    fun `desktop sign in clears the firestore cache`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")
        try {
            var reads = 0
            val query = cachedQuery("signInTest") { ++reads }
            assertEquals(1, query.first())
            val connection = mockConnection(200, """{"localId":"other","email":"o@example.com","idToken":"t"}""")

            FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
            }) { connection }.signInWithEmailAndPassword("o@example.com", "secret")

            assertEquals(2, query.first())
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop platform factory creates a Firebase auth service`() {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")

        try {
            val service = createFirebaseAuthPlatformService()
            assertTrue(service is FirebaseAuthPlatformService)
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop sign in uses local auth emulator when enabled`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        val previousEmulatorEnabled = System.getProperty("FIREBASE_AUTH_EMULATOR_ENABLED")
        val previousEmulatorHost = System.getProperty("FIREBASE_AUTH_EMULATOR_HOST")
        val previousEmulatorPort = System.getProperty("FIREBASE_AUTH_EMULATOR_PORT")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")
        System.setProperty("FIREBASE_AUTH_EMULATOR_ENABLED", "true")
        System.setProperty("FIREBASE_AUTH_EMULATOR_HOST", "localhost")
        System.setProperty("FIREBASE_AUTH_EMULATOR_PORT", "9099")

        try {
            val connection = mockConnection(
                200,
                """{"localId":"svc-user","email":"svc@example.com","displayName":"Svc User","idToken":"svc-token"}""",
            )

            val service = FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { requestUrl ->
                assertEquals(
                    "http://localhost:9099/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=desktop-test-key",
                    requestUrl,
                )
                connection
            }
            val user = service.signInWithEmailAndPassword("svc@example.com", "secret")

            assertEquals("svc-user", user?.uid)
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
            restoreSystemProperty("FIREBASE_AUTH_EMULATOR_ENABLED", previousEmulatorEnabled)
            restoreSystemProperty("FIREBASE_AUTH_EMULATOR_HOST", previousEmulatorHost)
            restoreSystemProperty("FIREBASE_AUTH_EMULATOR_PORT", previousEmulatorPort)
        }
    }

    @Test
    fun `desktop sign in returns null when api key is missing`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.clearProperty("FIREBASE_WEB_API_KEY")

        try {
            val service =
                FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}, apiKeyProvider = { null }) {
                    error("should not be called")
                }
            assertNull(service.signInWithEmailAndPassword("svc@example.com", "secret"))
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop sign in returns null when server rejects request`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")

        try {
            val connection = mockConnection(
                400,
                """{"error":{"message":"bad request"}}""",
            )

            val service = FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { _ -> connection }
            assertNull(service.signInWithEmailAndPassword("svc@example.com", "secret"))
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop auth helpers normalize emulator urls and escaped json strings`() {
        assertEquals(
            "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signIn?key=key",
            buildDesktopAuthUrl("accounts:signIn", "key", null, null),
        )
        assertEquals(
            "http://auth.local:9199/identitytoolkit.googleapis.com/v1/accounts:signIn?key=key",
            buildDesktopAuthUrl("accounts:signIn", "key", "https://auth.local/", "9199"),
        )
        assertEquals(
            "http://auth.local:9099/identitytoolkit.googleapis.com/v1/accounts:signIn?key=key",
            buildDesktopAuthUrl("accounts:signIn", "key", "auth.local:9099", null),
        )

        val value = "backslash\\ quote\" newline\n carriage\r tab\t"
        val json = """{"value":"${escapeJson(value)}"}"""
        assertEquals(value, extractJsonString(json, "value"))
        assertNull(extractJsonString("""{"other":"value"}""", "value"))
    }

    @Test
    fun `desktop auth rejects successful response without local user id`() = runBlocking {
        val service = FirebaseAuthPlatformService(
            liveSignIn = noLiveSignIn,
            liveSignOut = {},
            apiKeyProvider = { "test-key" },
            connectionFactory = { mockConnection(200, """{"email":"user@example.com"}""") },
        )

        assertNull(service.signInWithEmailAndPassword("user@example.com", "secret"))
    }

    @Test
    fun `desktop create user returns user without verification when no id token is returned`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")

        try {
            val signUpConnection = mockConnection(
                200,
                """{"localId":"new-user","email":"new@example.com","displayName":"New User"}""",
            )

            val service =
                FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { _ -> signUpConnection }
            val user = service.createUserWithEmailAndPassword("new@example.com", "secret")

            assertEquals("new-user", user?.uid)
            assertEquals("new@example.com", user?.email)
            assertNull(user?.idToken)
            assertTrue(service.isSignedIn())
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop create user stores the display name and sends the verification mail`() = runBlocking {
        val requests = mutableListOf<Pair<String, ByteArrayOutputStream>>()
        val service =
            FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
            }, apiKeyProvider = { "test-key" }) { url ->
                val body = if (url.contains("accounts:signUp")) {
                    """{"localId":"new-user","email":"new@example.com","idToken":"new-token"}"""
                } else {
                    "{}"
                }
                val output = ByteArrayOutputStream()
                requests += url to output
                mockConnection(200, body).also { every { it.outputStream } returns output }
            }

        val user = service.createUserWithEmailAndPassword("new@example.com", "secret", " Max Muster ")

        assertEquals("Max Muster", user?.displayName)
        assertEquals("Max Muster", service.currentUser()?.displayName)
        assertEquals("new-token", user?.idToken)
        val endpoints = requests.map { (url, _) -> url.substringAfter("v1/").substringBefore("?") }
        assertEquals(listOf("accounts:signUp", "accounts:update", "accounts:sendOobCode"), endpoints)
        val updateBody = requests[1].second.toString(StandardCharsets.UTF_8)
        assertTrue(""""displayName": "Max Muster"""" in updateBody, updateBody)
        assertTrue(""""idToken": "new-token"""" in updateBody, updateBody)
    }

    @Test
    fun `desktop create user keeps the account when storing the display name fails`() = runBlocking {
        val service =
            FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
            }, apiKeyProvider = { "test-key" }) { url ->
                when {
                    url.contains("accounts:signUp") ->
                        mockConnection(
                            200,
                            """{"localId":"new-user","email":"new@example.com","idToken":"new-token"}""",
                        )
                    url.contains("accounts:update") -> mockConnection(400, null)
                    else -> mockConnection(200, "{}")
                }
            }

        val user = service.createUserWithEmailAndPassword("new@example.com", "secret", "Max Muster")

        assertEquals("new-user", user?.uid)
        assertNull(user?.displayName)
    }

    @Test
    fun `desktop create user without a name does not call accounts update`() = runBlocking {
        val urls = mutableListOf<String>()
        val service =
            FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
            }, apiKeyProvider = { "test-key" }) { url ->
                urls += url
                mockConnection(200, """{"localId":"new-user","email":"new@example.com","idToken":"new-token"}""")
            }

        service.createUserWithEmailAndPassword("new@example.com", "secret", "  ")

        assertTrue(urls.none { "accounts:update" in it }, urls.toString())
    }

    @Test
    fun `the e-mail confirmation is read from the id token claim`() {
        fun token(claims: String) =
            "header." + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toByteArray()) + ".sig"

        assertTrue(emailVerifiedFromToken(token("""{"email_verified":true}""")))
        assertEquals(false, emailVerifiedFromToken(token("""{"email_verified":false}""")))
        assertEquals(false, emailVerifiedFromToken(token("""{"sub":"x"}""")))
        assertEquals(false, emailVerifiedFromToken("not-a-token"))
        assertEquals(false, emailVerifiedFromToken("a.%%%.c"))
        assertEquals(false, emailVerifiedFromToken(null))
    }

    @Test
    fun `desktop sign in reports the confirmed e-mail address of the token`() = runBlocking {
        val payload = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"email_verified":true}""".toByteArray())
        val service =
            FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}, apiKeyProvider = { "test-key" }) {
                mockConnection(200, """{"localId":"u","email":"a@b.de","idToken":"h.$payload.s"}""")
            }

        assertTrue(service.signInWithEmailAndPassword("a@b.de", "secret")?.emailVerified == true)
    }

    @Test
    fun `desktop resend sends the verification mail for the signed in user`() = runBlocking {
        val urls = mutableListOf<String>()
        val service =
            FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
            }, apiKeyProvider = { "test-key" }) { url ->
                urls += url
                mockConnection(200, """{"localId":"u","email":"a@b.de","idToken":"token"}""")
            }

        assertEquals(false, service.resendVerificationEmail())
        service.signInWithEmailAndPassword("a@b.de", "secret")
        assertTrue(service.resendVerificationEmail())

        assertTrue(urls.last().contains("accounts:sendOobCode"), urls.toString())
    }

    @Test
    fun `lookup response yields the provider ids`() {
        val body = """{"users":[{"providerUserInfo":[{"providerId":"password"},{"providerId":"google.com"}]}]}"""

        assertEquals(listOf("password", "google.com"), providerIdsFromLookup(body))
    }

    @Test
    fun `lookup without users yields no provider ids`() {
        assertTrue(providerIdsFromLookup("{}").isEmpty())
        assertTrue(providerIdsFromLookup("kaputt").isEmpty())
    }

    @Test
    fun `desktop sign in methods come from the accounts lookup of the signed in user`() = runBlocking {
        val urls = mutableListOf<String>()
        val body = """{"localId":"u","idToken":"token","users":[{"providerUserInfo":[{"providerId":"password"},""" +
            """{"providerId":"google.com"}]}]}"""
        val service = FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {
        }, apiKeyProvider = { "test-key" }) { url ->
            urls += url
            mockConnection(200, body)
        }

        assertTrue(service.signInMethods().isEmpty())
        assertTrue(urls.isEmpty())

        service.signInWithEmailAndPassword("a@b.de", "secret")
        assertEquals(setOf(PASSWORD, GOOGLE), service.signInMethods())
        assertTrue(urls.last().contains("accounts:lookup"), urls.toString())
    }

    @Test
    fun `desktop create user returns null when sign up response is missing a user`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")

        try {
            val failedConnection = mockConnection(
                400,
                """{"error":{"message":"signup failed"}}""",
            )

            val service =
                FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { _ -> failedConnection }
            assertNull(service.createUserWithEmailAndPassword("new@example.com", "secret"))
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop create user succeeds when verification email succeeds`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")

        try {
            val signUpConnection = mockConnection(
                200,
                """{"localId":"new-user","email":"new@example.com","displayName":"New User","idToken":"new-token"}""",
            )
            val verifyConnection = mockConnection(
                200,
                """{"kind":"identitytoolkit#GetOobConfirmationCodeResponse"}""",
            )

            var callCount = 0
            val service = FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { _ ->
                callCount += 1
                if (callCount == 1) signUpConnection else verifyConnection
            }
            val user = service.createUserWithEmailAndPassword("new@example.com", "secret")

            assertEquals("new-user", user?.uid)
            assertEquals("new-user", service.currentUserId())
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    @Test
    fun `desktop create user fails when verification email fails`() = runBlocking {
        val previousKey = System.getProperty("FIREBASE_WEB_API_KEY")
        System.setProperty("FIREBASE_WEB_API_KEY", "desktop-test-key")

        try {
            val signUpConnection = mockConnection(
                200,
                """{"localId":"new-user","email":"new@example.com","displayName":"New User","idToken":"new-token"}""",
            )
            val failedVerificationConnection = mockConnection(
                500,
                """{"error":{"message":"verification failed"}}""",
            )

            var callCount = 0
            val service = FirebaseAuthPlatformService(liveSignIn = noLiveSignIn, liveSignOut = {}) { _ ->
                callCount += 1
                if (callCount == 1) signUpConnection else failedVerificationConnection
            }
            assertNull(service.createUserWithEmailAndPassword("new@example.com", "secret"))
        } finally {
            restoreSystemProperty("FIREBASE_WEB_API_KEY", previousKey)
        }
    }

    /** Answers each endpoint from [responses] and records the endpoint and body of every request. */
    private class PasswordChangeServer {
        val responses = mutableMapOf(
            "accounts:signInWithPassword" to (200 to """{"localId":"u1","email":"max@example.com","idToken":"t0"}"""),
            "accounts:update" to (200 to """{"localId":"u1","idToken":"new-token"}"""),
        )
        val requests = mutableListOf<Pair<String, ByteArrayOutputStream>>()
        val offline = mutableSetOf<String>()
        val liveSignIns = mutableListOf<Pair<String, String>>()

        fun service(connection: (Int, String) -> HttpURLConnection) = FirebaseAuthPlatformService(
            liveSignIn = { email, password -> liveSignIns += email to password },
            liveSignOut = {},
            apiKeyProvider = { "test-key" },
        ) { url ->
            val endpoint = url.substringAfter("v1/").substringBefore("?")
            if (endpoint in offline) throw IOException("offline")
            val (status, body) = responses.getValue(endpoint)
            val output = ByteArrayOutputStream()
            requests += endpoint to output
            connection(status, body).also { every { it.outputStream } returns output }
        }

        fun endpoints() = requests.map { it.first }
    }

    private fun passwordChangeConnection(status: Int, body: String): HttpURLConnection =
        mockConnection(status, body).also {
            every { it.errorStream } returns
                if (status in 200..299) null else ByteArrayInputStream(body.toByteArray(StandardCharsets.UTF_8))
        }

    @Test
    fun `desktop change password without a signed in user fails`() = runBlocking {
        val server = PasswordChangeServer()

        val result = server.service(::passwordChangeConnection).changePassword("alt", "Neu-Passwort1")

        assertIs<AuthException.PasswordChangeFailed>(result.exceptionOrNull())
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun `desktop change password stops at a wrong current password`() = runBlocking {
        val server = PasswordChangeServer()
        val service = server.service(::passwordChangeConnection)
        service.signInWithEmailAndPassword("max@example.com", "alt")
        server.requests.clear()
        server.responses["accounts:signInWithPassword"] = 400 to """{"error":{"message":"INVALID_LOGIN_CREDENTIALS"}}"""

        val result = service.changePassword("falsch", "Neu-Passwort1")

        assertIs<AuthException.WrongCurrentPassword>(result.exceptionOrNull())
        assertEquals(listOf("accounts:signInWithPassword"), server.endpoints())
    }

    @Test
    fun `desktop change password sets the new password and switches to the new token`() = runBlocking {
        val server = PasswordChangeServer()
        val service = server.service(::passwordChangeConnection)
        service.signInWithEmailAndPassword("max@example.com", "alt")
        server.requests.clear()
        server.responses["accounts:signInWithPassword"] =
            200 to """{"localId":"u1","email":"max@example.com","idToken":"verify-token"}"""

        val result = service.changePassword("alt", "Neu-Passwort1")

        assertTrue(result.isSuccess)
        assertEquals(listOf("accounts:signInWithPassword", "accounts:update"), server.endpoints())
        val updateBody = server.requests[1].second.toString(StandardCharsets.UTF_8)
        assertTrue(""""password": "Neu-Passwort1"""" in updateBody, updateBody)
        assertTrue(""""idToken": "verify-token"""" in updateBody, updateBody)
        assertEquals("new-token", service.currentUserIdToken())
        assertEquals("u1", service.currentUserId())
        assertEquals("max@example.com" to "Neu-Passwort1", server.liveSignIns.last())
    }

    @Test
    fun `desktop change password reports a locked account as a failure not a wrong password`() = runBlocking<Unit> {
        val server = PasswordChangeServer()
        val service = server.service(::passwordChangeConnection)
        service.signInWithEmailAndPassword("max@example.com", "alt")
        server.responses["accounts:signInWithPassword"] = 400 to """{"error":"TOO_MANY_ATTEMPTS_TRY_LATER"}"""

        val result = service.changePassword("alt", "Neu-Passwort1")

        assertIs<AuthException.PasswordChangeFailed>(result.exceptionOrNull())
    }

    @Test
    fun `desktop change password maps a network error`() = runBlocking<Unit> {
        val server = PasswordChangeServer()
        val service = server.service(::passwordChangeConnection)
        service.signInWithEmailAndPassword("max@example.com", "alt")
        server.offline += "accounts:signInWithPassword"

        val result = service.changePassword("alt", "Neu-Passwort1")

        assertIs<AuthException.PasswordChangeFailed>(result.exceptionOrNull())
    }

    @Test
    fun `desktop change password maps a rejected update`() = runBlocking {
        val server = PasswordChangeServer()
        val service = server.service(::passwordChangeConnection)
        service.signInWithEmailAndPassword("max@example.com", "alt")
        server.responses["accounts:update"] = 400 to """{"error":{"message":"WEAK_PASSWORD : too short"}}"""
        assertIs<AuthException.WeakPassword>(service.changePassword("alt", "kurz").exceptionOrNull())

        server.responses["accounts:update"] = 500 to """{"error":{"message":"INTERNAL"}}"""
        val failed = service.changePassword("alt", "Neu-Passwort1")
        assertIs<AuthException.PasswordChangeFailed>(failed.exceptionOrNull())
        assertEquals("t0", service.currentUserIdToken())
    }

    private fun mockConnection(status: Int, body: String?): HttpURLConnection {
        val connection = mockk<HttpURLConnection>()
        every { connection.responseCode } returns status
        every { connection.outputStream } returns ByteArrayOutputStream()
        every { connection.setRequestMethod(any()) } just Runs
        every { connection.setRequestProperty(any(), any()) } just Runs
        every { connection.doOutput = any() } just Runs
        every { connection.requestMethod = any() } just Runs
        every { connection.doOutput } returns true
        every { connection.requestMethod } returns "POST"

        val responseBytes = (body ?: "").toByteArray(StandardCharsets.UTF_8)
        every { connection.inputStream } returns ByteArrayInputStream(responseBytes)
        every { connection.errorStream } returns
            if (status in 200..299) null else ByteArrayInputStream("error".toByteArray(StandardCharsets.UTF_8))
        return connection
    }

    private fun restoreSystemProperty(key: String, previousValue: String?) {
        if (previousValue == null) {
            System.clearProperty(key)
        } else {
            System.setProperty(key, previousValue)
        }
    }

    @Test
    fun `sign-in and sign-out also drive the live firestore session`() = runBlocking {
        val events = mutableListOf<String>()
        val service = FirebaseAuthPlatformService(
            liveSignIn = { email, password -> events += "in:$email:$password" },
            liveSignOut = { events += "out" },
            apiKeyProvider = { "test-key" },
        ) { mockConnection(200, """{"localId":"u","email":"a@b.de","idToken":"token"}""") }

        service.signInWithEmailAndPassword("a@b.de", "secret")
        service.signOut()

        assertEquals(listOf("in:a@b.de:secret", "out"), events)
    }
}

private val noLiveSignIn: (String, String) -> Unit = { _, _ -> }
