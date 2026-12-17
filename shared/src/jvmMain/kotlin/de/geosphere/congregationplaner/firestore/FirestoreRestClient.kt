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
 * Gemeinsamer Zugriff der Desktop-Repositories auf die Firestore-REST-API des Emulators.
 *
 * @param signInRequiredMessage Fehlermeldung, falls kein ID-Token vorhanden ist; `null` erlaubt
 *   Anfragen ohne Anmeldung (z. B. für die Organisationsstruktur vor dem Login).
 */
internal class FirestoreRestClient(
    private val httpClient: HttpClient,
    private val idTokenProvider: () -> String?,
    private val signInRequiredMessage: String?,
) {
    /** Sendet die Anfrage und liefert den Body; Antworten außerhalb von 2xx werfen [FirestoreHttpException]. */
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

    // Abfragen per POST (:runQuery, :runAggregationQuery) lesen nur; alle anderen Methoden außer GET ändern Daten.
    private fun isWrite(method: String, url: String): Boolean =
        method != "GET" && !(method == "POST" && (url.endsWith(":runQuery") || url.endsWith(":runAggregationQuery")))

    /** Wie [request], liefert für nicht existierende Dokumente (HTTP 404) aber `null`. */
    fun requestOrNull(method: String, url: String): String? = try {
        request(method, url)
    } catch (exception: FirestoreHttpException) {
        if (exception.status == HTTP_NOT_FOUND) null else throw exception
    }

    // Die Pfadsegmente werden einzeln kodiert, die Schrägstriche dazwischen bleiben erhalten.
    fun collectionUrl(collectionPath: String): String =
        "${firestoreDocumentsUrl()}/${collectionPath.split('/').joinToString("/", transform = ::encode)}"

    fun documentUrl(collectionPath: String, id: String): String = "${collectionUrl(collectionPath)}/${encode(id)}"

    /** Führt [writes] atomar aus (`documents:commit`): alle Schreibzugriffe gelten oder keiner. */
    fun commit(writes: List<JsonObject>) {
        val body = JsonObject().apply { add("writes", JsonArray().apply { writes.forEach(::add) }) }
        request("POST", "${firestoreDocumentsUrl()}:commit", body.toString())
    }

    /** Ein Schreibzugriff für [commit]: legt das Dokument an oder überschreibt es (mit [mask] nur diese Felder). */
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

    // Der Ressourcenname eines Dokuments: `projects/{id}/databases/(default)/documents/{Pfad}`.
    private fun documentName(documentPath: String): String =
        "${firestoreDocumentsUrl().substringAfter("/v1/")}/$documentPath"

    /** Query-Parameter, mit denen ein PATCH nur die angegebenen Felder überschreibt. */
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

/** Eine zufällige Dokument-ID im Format der Firestore-Auto-IDs, wenn sie vor dem Schreiben feststehen muss. */
internal fun newDocumentId(): String = buildString { repeat(AUTO_ID_LENGTH) { append(AUTO_ID_ALPHABET.random()) } }

// URLEncoder schreibt ein Leerzeichen als „+“; in einem Pfadsegment wäre das ein echtes Pluszeichen.
internal fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

private const val DEFAULT_FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080"

private const val FIRESTORE_REMOTE_HOST = "https://firestore.googleapis.com"

/**
 * Die Dokument-URL der Datenbank: der Emulator oder die Online-Datenbank, siehe [desktopFirestoreUsesEmulator].
 * Online gelten die Firestore-Rules mit dem ID-Token des angemeldeten Nutzers.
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
 * Ob Firestore den Emulator nutzt: Der Schalter `FIREBASE_USE_EMULATOR` hat Vorrang; fehlt er, gilt der Emulator nur,
 * wenn ein Firestore-Emulator-Host gesetzt ist oder die Anmeldung den Emulator nutzt. Ohne jede Einstellung (etwa die
 * installierte App) geht Firestore wie die Anmeldung online, sonst passte das ID-Token nicht zur Datenbank (CP-223).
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

/** Host und Port des Firestore-Emulators, z. B. `127.0.0.1:8080`. */
internal fun firestoreEmulatorHost(): String {
    val host = configuredFirestoreEmulatorHost() ?: DEFAULT_FIRESTORE_EMULATOR_HOST
    val normalizedHost = host.removePrefix("http://").removePrefix("https://").trimEnd('/')
    return if (':' in normalizedHost.substringAfterLast(']')) normalizedHost else "$normalizedHost:8080"
}

/** Ein Firestore-Dokument aus einer REST-Antwort: die Dokument-ID und dessen `fields`. */
internal data class FirestoreRestDocument(val id: String, val fields: JsonObject)

internal fun parseDocument(document: JsonObject): FirestoreRestDocument {
    val name = document.get("name")?.asString ?: throw IOException("Firestore returned a document without a name.")
    return FirestoreRestDocument(name.substringAfterLast('/'), document.getAsJsonObject("fields") ?: JsonObject())
}

internal fun parseDocument(response: String): FirestoreRestDocument =
    parseDocument(JsonParser.parseString(response).asJsonObject)

/** Liest die Dokumente einer List-Antwort; eine leere Collection liefert kein `documents`-Feld. */
internal fun parseDocuments(response: String): List<FirestoreRestDocument> =
    JsonParser.parseString(response).asJsonObject.getAsJsonArray("documents")
        ?.map { parseDocument(it.asJsonObject) }
        .orEmpty()

// Die REST-API begrenzt die Seitengröße (Standard 100); größere Werte werden gekürzt.
private const val LIST_PAGE_SIZE = 300

/** Liest alle Dokumente einer Collection und folgt dabei dem `nextPageToken` jeder Seite. */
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

internal fun firestoreString(value: String): JsonObject = JsonObject().apply { addProperty("stringValue", value) }

internal fun firestoreNullableString(value: String?): JsonObject =
    value?.let(::firestoreString) ?: JsonObject().apply { add("nullValue", JsonNull.INSTANCE) }

internal fun firestoreBoolean(value: Boolean): JsonObject = JsonObject().apply { addProperty("booleanValue", value) }

// Die REST-API überträgt 64-Bit-Ganzzahlen als String.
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

// Einträge, die kein String sind, werden übersprungen; ein fehlendes Feld ist eine leere Map.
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

// Einträge, die keine Ganzzahl sind, werden übersprungen; ein fehlendes Feld ist eine leere Liste.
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

/** Führt [block] auf [Dispatchers.IO] aus und bildet Fehler (außer Abbruch) auf [Result.failure] ab. */
internal suspend fun <T> runCatchingIo(block: () -> T): Result<T> = try {
    Result.success(withContext(Dispatchers.IO) { block() })
} catch (exception: CancellationException) {
    throw exception
} catch (exception: Exception) {
    Result.failure(exception)
}
