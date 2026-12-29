package de.geosphere.congregationplaner.firestore

import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.geosphere.congregationplaner.auth.data.DesktopEnv
import de.geosphere.congregationplaner.auth.data.desktopAuthEmulatorUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

/**
 * Shared access of the desktop repositories to the Firestore REST API of the emulator.
 *
 * @param signInRequiredMessage Error message if there is no ID token; `null` allows requests without sign-in (e.g. for
 *   the organization structure before login).
 */
internal class FirestoreRestClient(
    private val httpClient: HttpClient,
    private val idTokenProvider: () -> String?,
    private val signInRequiredMessage: String?,
) {
    /** Sends the request and returns the body; answers outside 2xx throw [FirestoreHttpException]. */
    fun request(method: String, url: String, body: String? = null): String {
        if (isWrite(method, url)) DemoModeGate.checkWritable()
        val token = idTokenProvider()?.takeIf(String::isNotBlank)
        if (token == null && signInRequiredMessage != null) throw IllegalStateException(signInRequiredMessage)
        val request = HttpRequest.newBuilder(URI(url))
            .timeout(Duration.ofSeconds(10))
            .apply {
                if (token != null) header("Authorization", "Bearer $token")
                if (method == "GET") {
                    GET()
                } else {
                    if (body != null) header("Content-Type", "application/json")
                    val publisher = body?.let(HttpRequest.BodyPublishers::ofString)
                        ?: HttpRequest.BodyPublishers.noBody()
                    method(method, publisher)
                }
            }.build()
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) throw FirestoreHttpException(response.statusCode())
        if (isWrite(method, url)) DesktopFirestoreCache.onWrite()
        return response.body()
    }

    // Queries via POST (:runQuery, :runAggregationQuery) only read; all other methods except GET change data.
    private fun isWrite(method: String, url: String): Boolean =
        method != "GET" && !(method == "POST" && (url.endsWith(":runQuery") || url.endsWith(":runAggregationQuery")))

    /** Like [request], but returns `null` for non-existing documents (HTTP 404). */
    fun requestOrNull(method: String, url: String): String? = try {
        request(method, url)
    } catch (exception: FirestoreHttpException) {
        if (exception.status == HTTP_NOT_FOUND) null else throw exception
    }

    // The path segments are encoded individually, the slashes between them are kept.
    fun collectionUrl(collectionPath: String): String =
        "${firestoreDocumentsUrl()}/${collectionPath.split('/').joinToString("/", transform = ::encode)}"

    fun documentUrl(collectionPath: String, id: String): String = "${collectionUrl(collectionPath)}/${encode(id)}"

    /** Executes [writes] atomically (`documents:commit`): all writes apply or none. */
    fun commit(writes: List<JsonObject>) {
        val body = JsonObject().apply { add("writes", JsonArray().apply { writes.forEach(::add) }) }
        request("POST", "${firestoreDocumentsUrl()}:commit", body.toString())
    }

    /** A write for [commit]: creates or overwrites the document (with [mask] only these fields). */
    fun writeUpdate(documentPath: String, fields: JsonObject, mask: List<String>? = null): JsonObject =
        JsonObject().apply {
            add(
                "update",
                JsonObject().apply {
                    addProperty("name", documentName(documentPath))
                    add("fields", fields)
                },
            )
            if (mask != null) {
                add("updateMask", JsonObject().apply { add("fieldPaths", JsonArray().apply { mask.forEach(::add) }) })
            }
        }

    fun writeDelete(documentPath: String): JsonObject =
        JsonObject().apply { addProperty("delete", documentName(documentPath)) }

    // The resource name of a document: `projects/{id}/databases/(default)/documents/{path}`.
    private fun documentName(documentPath: String): String =
        "${firestoreDocumentsUrl().substringAfter("/v1/")}/$documentPath"

    /** Query parameters with which a PATCH overwrites only the given fields. */
    fun updateMask(fieldNames: List<String>): String =
        fieldNames.joinToString("&") { field -> "updateMask.fieldPaths=${encode(field)}" }

    companion object {
        private const val HTTP_NOT_FOUND = 404

        fun defaultHttpClient(): HttpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build()
    }
}

internal class FirestoreHttpException(val status: Int) : IOException("Firestore request failed with HTTP $status.")

private const val AUTO_ID_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
private const val AUTO_ID_LENGTH = 20

/** A random document ID in the format of the Firestore auto IDs, when it must be fixed before writing. */
internal fun newDocumentId(): String = buildString { repeat(AUTO_ID_LENGTH) { append(AUTO_ID_ALPHABET.random()) } }

// URLEncoder writes a blank as "+"; in a path segment that would be a real plus sign.
internal fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

private const val DEFAULT_FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080"

private const val FIRESTORE_REMOTE_HOST = "https://firestore.googleapis.com"

/**
 * The document URL of the database: the emulator or the online database, see [desktopFirestoreUsesEmulator].
 * Online the Firestore rules apply with the ID token of the signed-in user.
 */
internal fun firestoreDocumentsUrl(): String {
    val projectId = DesktopEnv.getValue("FIREBASE_PROJECT_ID", "firebase.projectId")
        ?.takeIf(String::isNotBlank)
        ?: throw IllegalStateException("FIREBASE_PROJECT_ID is required to access Firestore.")
    val useEmulator = desktopFirestoreUsesEmulator()
    return firestoreDocumentsUrl(projectId, useEmulator, if (useEmulator) firestoreEmulatorHost() else "")
}

internal fun firestoreDocumentsUrl(projectId: String, useEmulator: Boolean, emulatorHost: String): String {
    val host = if (useEmulator) "http://$emulatorHost" else FIRESTORE_REMOTE_HOST
    return "$host/v1/projects/$projectId/databases/(default)/documents"
}

/**
 * Whether Firestore uses the emulator: the switch `FIREBASE_USE_EMULATOR` takes precedence; without it the emulator
 * applies only if a Firestore emulator host is set or the sign-in uses the emulator. Without any setting (e.g. the
 * installed app) Firestore goes online like the sign-in, otherwise the ID token would not fit the database (CP-223).
 */
internal fun firestoreEmulatorEnabled(useEmulator: Boolean?, firestoreHost: String?, authEmulator: Boolean): Boolean =
    useEmulator ?: (!firestoreHost.isNullOrBlank() || authEmulator)

internal fun desktopFirestoreUsesEmulator(): Boolean = firestoreEmulatorEnabled(
    useEmulator = DesktopEnv.useEmulatorSetting(),
    firestoreHost = configuredFirestoreEmulatorHost(),
    authEmulator = desktopAuthEmulatorUrl() != null,
)

private fun configuredFirestoreEmulatorHost(): String? =
    DesktopEnv.getValue("FIRESTORE_EMULATOR_HOST", "FIREBASE_FIRESTORE_EMULATOR_HOST", "firebase.firestoreEmulatorHost")

/** Host and port of the Firestore emulator, e.g. `127.0.0.1:8080`. */
internal fun firestoreEmulatorHost(): String {
    val host = configuredFirestoreEmulatorHost() ?: DEFAULT_FIRESTORE_EMULATOR_HOST
    val normalizedHost = host.removePrefix("http://").removePrefix("https://").trimEnd('/')
    return if (':' in normalizedHost.substringAfterLast(']')) normalizedHost else "$normalizedHost:8080"
}

/** A Firestore document from a REST answer: the document ID and its `fields`. */
internal data class FirestoreRestDocument(val id: String, val fields: JsonObject)

internal fun parseDocument(document: JsonObject): FirestoreRestDocument {
    val name = document.get("name")?.asString ?: throw IOException("Firestore returned a document without a name.")
    return FirestoreRestDocument(name.substringAfterLast('/'), document.getAsJsonObject("fields") ?: JsonObject())
}

internal fun parseDocument(response: String): FirestoreRestDocument =
    parseDocument(JsonParser.parseString(response).asJsonObject)

/** Reads the documents of a list answer; an empty collection returns no `documents` field. */
internal fun parseDocuments(response: String): List<FirestoreRestDocument> =
    JsonParser.parseString(response).asJsonObject.getAsJsonArray("documents")
        ?.map { parseDocument(it.asJsonObject) }
        .orEmpty()

// The REST API limits the page size (default 100); larger values are cut.
private const val LIST_PAGE_SIZE = 300

/** Reads all documents of a collection, following the `nextPageToken` of every page. */
internal fun FirestoreRestClient.listAllDocuments(collectionPath: String): List<FirestoreRestDocument> {
    val documents = mutableListOf<FirestoreRestDocument>()
    var pageToken: String? = null
    do {
        val tokenQuery = pageToken?.let { "&pageToken=${encode(it)}" }.orEmpty()
        val response = request("GET", "${collectionUrl(collectionPath)}?pageSize=$LIST_PAGE_SIZE$tokenQuery")
        documents += parseDocuments(response)
        pageToken = JsonParser.parseString(response).asJsonObject.get("nextPageToken")?.asString
    } while (!pageToken.isNullOrEmpty())
    return documents
}

/** The documents of the subcollection [collectionId] below [parentPath] whose [field] equals [value]. */
internal fun FirestoreRestClient.queryEquals(
    parentPath: String,
    collectionId: String,
    field: String,
    value: String,
): List<FirestoreRestDocument> {
    val filter = JsonObject().apply {
        add("field", JsonObject().apply { addProperty("fieldPath", field) })
        addProperty("op", "EQUAL")
        add("value", firestoreString(value))
    }
    val query = JsonObject().apply {
        add("from", JsonArray().apply { add(JsonObject().apply { addProperty("collectionId", collectionId) }) })
        add("where", JsonObject().apply { add("fieldFilter", filter) })
    }
    val body = JsonObject().apply { add("structuredQuery", query) }.toString()
    // Each result row holds a document, except the row that only reports the read time.
    return JsonParser.parseString(request("POST", "${collectionUrl(parentPath)}:runQuery", body))
        .asJsonArray
        .mapNotNull { row -> row.asJsonObject.getAsJsonObject("document") }
        .map { parseDocument(it) }
}

internal fun firestoreString(value: String): JsonObject = JsonObject().apply { addProperty("stringValue", value) }

internal fun firestoreNullableString(value: String?): JsonObject =
    value?.let(::firestoreString) ?: JsonObject().apply { add("nullValue", JsonNull.INSTANCE) }

internal fun firestoreBoolean(value: Boolean): JsonObject = JsonObject().apply { addProperty("booleanValue", value) }

// The REST API transmits 64-bit integers as strings.
internal fun firestoreNullableInteger(value: Int?): JsonObject =
    value?.let { JsonObject().apply { addProperty("integerValue", it.toString()) } }
        ?: JsonObject().apply { add("nullValue", JsonNull.INSTANCE) }

internal fun JsonObject.optionalIntField(name: String): Int? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject?.get("integerValue")?.asString?.toIntOrNull()

internal fun JsonObject.optionalStringField(name: String): String? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject?.get("stringValue")?.asString

internal fun firestoreStringArray(values: List<String>): JsonObject = JsonObject().apply {
    val array = JsonArray().apply { values.forEach { add(firestoreString(it)) } }
    add("arrayValue", JsonObject().apply { add("values", array) })
}

internal fun JsonObject.stringArrayField(name: String): List<String?> =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject
        ?.getAsJsonObject("arrayValue")
        ?.getAsJsonArray("values")
        ?.map { it.asJsonObject.get("stringValue")?.asString }
        .orEmpty()

internal fun firestoreStringMap(values: Map<String, String>): JsonObject = JsonObject().apply {
    val fields = JsonObject().apply { values.forEach { (key, value) -> add(key, firestoreString(value)) } }
    add("mapValue", JsonObject().apply { add("fields", fields) })
}

// Entries that are not a string are skipped; a missing field is an empty map.
internal fun JsonObject.stringMapField(name: String): Map<String, String> =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject
        ?.getAsJsonObject("mapValue")
        ?.getAsJsonObject("fields")
        ?.entrySet()
        ?.mapNotNull { (key, value) -> value.asJsonObject.get("stringValue")?.asString?.let { key to it } }
        ?.toMap()
        .orEmpty()

internal fun firestoreIntegerArray(values: List<Int>): JsonObject = JsonObject().apply {
    val array = JsonArray().apply { values.forEach { add(firestoreNullableInteger(it)) } }
    add("arrayValue", JsonObject().apply { add("values", array) })
}

// Entries that are not an integer are skipped; a missing field is an empty list.
internal fun JsonObject.intArrayField(name: String): List<Int> = get(name)?.takeIf { it.isJsonObject }?.asJsonObject
    ?.getAsJsonObject("arrayValue")
    ?.getAsJsonArray("values")
    ?.mapNotNull { it.asJsonObject.get("integerValue")?.asString?.toIntOrNull() }
    .orEmpty()

internal fun JsonObject.booleanField(name: String): Boolean = optionalBooleanField(name) ?: false

internal fun JsonObject.optionalBooleanField(name: String): Boolean? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject?.get("booleanValue")?.asBoolean

internal fun firestoreFields(fields: JsonObject): String = JsonObject().apply { add("fields", fields) }.toString()

internal fun JsonObject.stringField(name: String): String {
    val value = get(name) ?: return ""
    if (!value.isJsonObject || !value.asJsonObject.has("stringValue")) {
        throw IllegalArgumentException("Firestore field '$name' must be a string.")
    }
    return value.asJsonObject.get("stringValue").asString
}

/** Runs [block] on [Dispatchers.IO] and maps errors (except cancellation) to [Result.failure]. */
internal suspend fun <T> runCatchingIo(block: () -> T): Result<T> = try {
    Result.success(withContext(Dispatchers.IO) { block() })
} catch (exception: CancellationException) {
    throw exception
} catch (exception: Exception) {
    Result.failure(exception)
}
