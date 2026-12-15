package de.geosphere.congregationplaner.auth.data

import com.google.gson.JsonParser
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod
import de.geosphere.congregationplaner.auth.domain.model.signInMethodsOf
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.firestore.DesktopFirestoreCache
import de.geosphere.congregationplaner.firestore.DesktopLiveFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Base64

actual fun createFirebaseAuthPlatformService(): FirebaseAuthRepository = FirebaseAuthPlatformService()

class FirebaseAuthPlatformService(
    // Die Live-Listener (CP-217) brauchen eine eigene Anmeldung im Firebase-SDK mit denselben Zugangsdaten.
    private val liveSignIn: (email: String, password: String) -> Unit = DesktopLiveFirestore::signIn,
    private val liveSignOut: () -> Unit = DesktopLiveFirestore::signOut,
    private val apiKeyProvider: () -> String? = ::resolveDesktopApiKey,
    private val connectionFactory: (String) -> HttpURLConnection = { requestUrl ->
        URL(requestUrl).openConnection() as HttpURLConnection
    },
) : FirebaseAuthRepository {
    private var currentUser: FirebaseUser? = null

    override suspend fun signInWithEmailAndPassword(email: String, password: String): FirebaseUser? =
        withContext(Dispatchers.IO) {
            performDesktopAuthRequest(
                endpoint = "accounts:signInWithPassword",
                email = email,
                password = password,
            )
        }

    override suspend fun createUserWithEmailAndPassword(
        email: String,
        password: String,
        displayName: String?,
    ): FirebaseUser? = withContext(Dispatchers.IO) {
        val created = performDesktopAuthRequest(
            endpoint = "accounts:signUp",
            email = email,
            password = password,
        ) ?: return@withContext null

        val idToken = created.idToken ?: return@withContext created
        val name = displayName?.trim().orEmpty()
        // Scheitert nur das Speichern des Namens, bleibt das Konto bestehen; der Name lässt sich im Profil nachtragen.
        val user = if (name.isNotEmpty() && updateDisplayNameRequest(idToken, name)) {
            created.withDisplayName(name).also { currentUser = it }
        } else {
            created
        }
        if (sendVerificationEmailRequest(idToken)) user else null
    }

    override suspend fun resendVerificationEmail(): Boolean = withContext(Dispatchers.IO) {
        currentUser?.idToken?.let(::sendVerificationEmailRequest) ?: false
    }

    override suspend fun signOut() {
        currentUser = null
        liveSignOut()
        // Keine Daten des vorherigen Nutzers im Zwischenspeicher lassen (CP-214).
        DesktopFirestoreCache.clear()
    }

    override fun currentUserId(): String? = currentUser?.uid

    override fun currentUser(): FirebaseUser? = currentUser

    override fun currentUserIdToken(): String? = currentUser?.idToken

    override fun isSignedIn(): Boolean = currentUser != null

    // Linking needs Google sign-in, which the desktop does not offer; it only shows the linked methods.
    override suspend fun signInMethods(): Set<SignInMethod> = withContext(Dispatchers.IO) {
        val idToken = currentUser?.idToken ?: return@withContext emptySet()
        val apiKey = apiKeyProvider() ?: return@withContext emptySet()
        val response = runCatching {
            val connection = connectionFactory(buildDesktopAuthUrl("accounts:lookup", apiKey))
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use {
                it.write("{\"idToken\": \"${escapeJson(idToken)}\"}".toByteArray(StandardCharsets.UTF_8))
            }
            if (connection.responseCode in 200..299) connection.inputStream.bufferedReader().readText() else null
        }.getOrNull() ?: return@withContext emptySet()
        signInMethodsOf(providerIdsFromLookup(response))
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                changePasswordRequests(currentPassword, newPassword)
            } catch (exception: IOException) {
                Result.failure(AuthException.PasswordChangeFailed(exception))
            }
        }

    private fun changePasswordRequests(currentPassword: String, newPassword: String): Result<Unit> {
        val user = currentUser
        val email = user?.email
        val apiKey = apiKeyProvider()
        if (user == null || email == null || apiKey == null) return Result.failure(AuthException.PasswordChangeFailed())
        return verifiedToken(email, currentPassword, apiKey)
            .fold({ token -> setPassword(user, newPassword, token, apiKey) }, { Result.failure(it) })
    }

    /** A plain check of the current password: unlike a sign-in it keeps the cache and the live session. */
    private fun verifiedToken(email: String, password: String, apiKey: String): Result<String> {
        val verify = authRequest("accounts:signInWithPassword", apiKey, credentialsBody(email, password))
        val token = verify.takeIf { it.isSuccess }?.let { extractJsonString(it.body, "idToken") }
        return token?.let { Result.success(it) } ?: Result.failure(verifyFailure(verify))
    }

    private fun setPassword(user: FirebaseUser, password: String, token: String, apiKey: String): Result<Unit> {
        val update = authRequest("accounts:update", apiKey, passwordUpdateBody(token, password))
        if (!update.isSuccess) {
            val weak = "WEAK_PASSWORD" in update.body
            return Result.failure(if (weak) AuthException.WeakPassword() else AuthException.PasswordChangeFailed())
        }
        // Changing the password revokes the old tokens; keep the new one and restart the live listeners.
        currentUser = user.withIdToken(extractJsonString(update.body, "idToken") ?: token)
        liveSignIn(user.email.orEmpty(), password)
        return Result.success(Unit)
    }

    // Only a rejected password is "wrong"; a lockout or a server error must not tell the user to retype it.
    private fun verifyFailure(response: AuthResponse): AuthException =
        if (WRONG_PASSWORD_CODES.any { it in response.body }) {
            AuthException.WrongCurrentPassword()
        } else {
            AuthException.PasswordChangeFailed()
        }

    private fun credentialsBody(email: String, password: String) = """
        {
          "email": "${escapeJson(email)}",
          "password": "${escapeJson(password)}",
          "returnSecureToken": true
        }
    """.trimIndent()

    private fun passwordUpdateBody(idToken: String, password: String) = """
        {
          "idToken": "${escapeJson(idToken)}",
          "password": "${escapeJson(password)}",
          "returnSecureToken": true
        }
    """.trimIndent()

    private class AuthResponse(val code: Int, val body: String) {
        val isSuccess: Boolean get() = code in 200..299
    }

    private fun authRequest(endpoint: String, apiKey: String, body: String): AuthResponse {
        val connection = connectionFactory(buildDesktopAuthUrl(endpoint, apiKey))
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.use { stream -> stream.write(body.toByteArray(StandardCharsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return AuthResponse(code, stream?.bufferedReader()?.readText().orEmpty())
    }

    private fun performDesktopAuthRequest(endpoint: String, email: String, password: String): FirebaseUser? {
        val apiKey = apiKeyProvider() ?: return null
        val body = """
            {
              "email": "${escapeJson(email)}",
              "password": "${escapeJson(password)}",
              "returnSecureToken": true
            }
        """.trimIndent()

        val url = buildDesktopAuthUrl(endpoint, apiKey)
        val connection = connectionFactory(url)
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.use { stream ->
            stream.write(body.toByteArray(StandardCharsets.UTF_8))
        }

        val responseCode = connection.responseCode
        val responseText = if (responseCode in 200..299) {
            connection.inputStream.bufferedReader().readText()
        } else {
            connection.errorStream?.bufferedReader()?.readText() ?: ""
        }

        if (responseCode !in 200..299) {
            return null
        }

        val uid = extractJsonString(responseText, "localId")
        val emailValue = extractJsonString(responseText, "email") ?: email
        val displayName = extractJsonString(responseText, "displayName")
        val idToken = extractJsonString(responseText, "idToken")

        if (uid.isNullOrBlank()) {
            return null
        }

        // Ein neu angemeldetes Konto sieht nichts, was mit den Rechten eines anderen gelesen wurde (CP-214).
        DesktopFirestoreCache.clear()
        liveSignIn(email, password)
        currentUser = object : FirebaseUser {
            override val uid: String = uid
            override val email: String? = emailValue
            override val displayName: String? = displayName
            override val idToken: String? = idToken
            override val emailVerified: Boolean = emailVerifiedFromToken(idToken)
        }
        return currentUser
    }

    private fun updateDisplayNameRequest(idToken: String, displayName: String): Boolean {
        val apiKey = apiKeyProvider() ?: return false
        val body = """
            {
              "idToken": "${escapeJson(idToken)}",
              "displayName": "${escapeJson(displayName)}",
              "returnSecureToken": false
            }
        """.trimIndent()
        return postAuthRequest("accounts:update", apiKey, body)
    }

    private fun sendVerificationEmailRequest(idToken: String): Boolean {
        val apiKey = apiKeyProvider() ?: return false
        val body = """
            {
              "requestType": "VERIFY_EMAIL",
              "idToken": "${escapeJson(idToken)}"
            }
        """.trimIndent()
        return postAuthRequest("accounts:sendOobCode", apiKey, body)
    }

    private fun postAuthRequest(endpoint: String, apiKey: String, body: String): Boolean {
        val connection = connectionFactory(buildDesktopAuthUrl(endpoint, apiKey))
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.use { stream ->
            stream.write(body.toByteArray(StandardCharsets.UTF_8))
        }
        return connection.responseCode in 200..299
    }

    private fun FirebaseUser.withIdToken(token: String): FirebaseUser {
        val source = this
        return object : FirebaseUser {
            override val uid: String = source.uid
            override val email: String? = source.email
            override val displayName: String? = source.displayName
            override val idToken: String? = token
            override val emailVerified: Boolean = source.emailVerified
        }
    }

    private fun FirebaseUser.withDisplayName(name: String): FirebaseUser {
        val source = this
        return object : FirebaseUser {
            override val uid: String = source.uid
            override val email: String? = source.email
            override val displayName: String? = name
            override val idToken: String? = source.idToken
            override val emailVerified: Boolean = source.emailVerified
        }
    }
}

private val WRONG_PASSWORD_CODES = listOf("INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD", "EMAIL_NOT_FOUND")

/**
 * Liest die Behauptung `email_verified` aus dem ID-Token. Die Desktop-Anmeldung hat keinen Refresh-Token: nach dem
 * Bestätigen der E-Mail-Adresse trägt erst ein neuer Token (neue Anmeldung) die Bestätigung.
 */
internal fun emailVerifiedFromToken(idToken: String?): Boolean {
    val payload = idToken?.split('.')?.getOrNull(1) ?: return false
    return runCatching {
        val json = String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8)
        JsonParser.parseString(json).asJsonObject.get("email_verified")?.asBoolean == true
    }.getOrDefault(false)
}

private fun buildDesktopAuthUrl(endpoint: String, apiKey: String): String {
    if (!isFirebaseAuthEmulatorEnabled()) {
        return "https://identitytoolkit.googleapis.com/v1/$endpoint?key=$apiKey"
    }

    val configuredHost = DesktopEnv.getValue("FIREBASE_AUTH_EMULATOR_HOST", "firebase.authEmulatorHost")
    val configuredPort = DesktopEnv.getValue("FIREBASE_AUTH_EMULATOR_PORT", "firebase.authEmulatorPort")
    return buildDesktopAuthUrl(endpoint, apiKey, configuredHost, configuredPort)
}

/** Die Adresse des Auth-Emulators (z. B. `http://127.0.0.1:9099/…`), `null` für die Online-Anmeldung (CP-217). */
internal fun desktopAuthEmulatorUrl(): String? = buildDesktopAuthUrl("", "").takeIf { isFirebaseAuthEmulatorEnabled() }

private fun isFirebaseAuthEmulatorEnabled(): Boolean = authEmulatorEnabled(
    useEmulator = DesktopEnv.useEmulatorSetting(),
    explicitEnabled = DesktopEnv.getValue("FIREBASE_AUTH_EMULATOR_ENABLED", "firebase.authEmulatorEnabled"),
    host = DesktopEnv.getValue("FIREBASE_AUTH_EMULATOR_HOST", "firebase.authEmulatorHost"),
    port = DesktopEnv.getValue("FIREBASE_AUTH_EMULATOR_PORT", "firebase.authEmulatorPort"),
)

/**
 * Der Schalter `FIREBASE_USE_EMULATOR` hat Vorrang; fehlt er, entscheidet `FIREBASE_AUTH_EMULATOR_ENABLED`, und
 * ohne beides gilt der Emulator, sobald ein Host oder Port gesetzt ist.
 */
internal fun authEmulatorEnabled(
    useEmulator: Boolean?,
    explicitEnabled: String?,
    host: String?,
    port: String?,
): Boolean {
    if (useEmulator != null) return useEmulator
    if (explicitEnabled != null) return explicitEnabled.equals("true", ignoreCase = true)
    return !host.isNullOrBlank() || !port.isNullOrBlank()
}

internal fun buildDesktopAuthUrl(
    endpoint: String,
    apiKey: String,
    configuredHost: String?,
    configuredPort: String?,
): String {
    val host = configuredHost ?: DEFAULT_EMULATOR_HOST
    val normalizedHost = host
        .removePrefix("http://")
        .removePrefix("https://")
        .trimEnd('/')
        .let { host ->
            if (':' in host.substringAfterLast('/')) {
                host
            } else {
                val port = configuredPort ?: DEFAULT_EMULATOR_PORT
                "$host:$port"
            }
        }

    return "http://$normalizedHost/identitytoolkit.googleapis.com/v1/$endpoint?key=$apiKey"
}

private const val DEFAULT_EMULATOR_HOST = "127.0.0.1:9099"
private const val DEFAULT_EMULATOR_PORT = "9099"

private fun resolveDesktopApiKey(): String? = DesktopEnv.getValue(
    "FIREBASE_WEB_API_KEY",
    "firebase.webApiKey",
    "FIREBASE_API_KEY",
    "firebase.apiKey",
)

internal fun escapeJson(value: String): String = value
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")
    .replace("\n", "\\n")
    .replace("\r", "\\r")
    .replace("\t", "\\t")

internal fun extractJsonString(json: String, key: String): String? {
    val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
    return pattern.find(json)?.groupValues?.getOrNull(1)?.let { raw ->
        raw.replace("\\\"", "\"")
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\\\", "\\")
    }
}
