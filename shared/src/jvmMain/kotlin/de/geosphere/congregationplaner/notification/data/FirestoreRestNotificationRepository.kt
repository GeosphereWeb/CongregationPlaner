package de.geosphere.congregationplaner.notification.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.firestoreStringArray
import de.geosphere.congregationplaner.firestore.newDocumentId
import de.geosphere.congregationplaner.firestore.parseDocument
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.notification.domain.model.AppNotification
import de.geosphere.congregationplaner.notification.domain.model.ReceivedNotification
import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import java.net.http.HttpClient
import kotlin.time.Instant

actual fun createNotificationRepository(): NotificationRepository = FirestoreRestNotificationRepository()

internal class FirestoreRestNotificationRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
) : NotificationRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before sending notifications.")

    // Über `commit`, weil nur dort die Serverzeit (`REQUEST_TIME`) gesetzt werden kann.
    override suspend fun send(
        congregation: CongregationRef,
        senderUid: String,
        notification: AppNotification,
    ): Result<Unit> = runCatchingIo {
        val fields = JsonObject().apply {
            notification.fieldValues(senderUid).forEach { (name, value) ->
                val list = value as? List<*>
                add(name, list?.let { firestoreStringArray(it.map { item -> "$item" }) } ?: firestoreString("$value"))
            }
        }
        val write = client.writeUpdate("${congregation.notificationsPath}/${newDocumentId()}", fields).apply {
            add("currentDocument", JsonObject().apply { addProperty("exists", false) })
            add(
                "updateTransforms",
                JsonArray().apply {
                    add(
                        JsonObject().apply {
                            addProperty("fieldPath", CREATED_AT_FIELD)
                            addProperty("setToServerValue", "REQUEST_TIME")
                        },
                    )
                },
            )
        }
        client.commit(listOf(write))
    }

    // Der Desktop sendet und räumt auf (CP-272), zeigt aber keine Benachrichtigungen an (ADR-0035).
    override suspend fun fetchSince(
        congregation: CongregationRef,
        groups: Set<EventAudience>,
        roles: Set<CongregationRole>,
        since: Instant,
    ): Result<List<ReceivedNotification>> =
        Result.failure(UnsupportedOperationException("The desktop app does not show notifications."))

    // Only `createdAt` below the cutoff: the rules let the admin list nothing else (CP-272).
    override suspend fun deleteCreatedBefore(congregation: CongregationRef, cutoff: Instant): Result<Unit> =
        runCatchingIo {
            val url = "${client.collectionUrl(congregation.documentPath)}:runQuery"
            // Each result row holds a document, except the row that only reports the read time.
            val ids = JsonParser.parseString(client.request("POST", url, oldNotificationsQuery(cutoff)))
                .asJsonArray
                .mapNotNull { row -> row.asJsonObject.getAsJsonObject("document") }
                .map { parseDocument(it).id }
            if (ids.isNotEmpty()) client.commit(ids.map { client.writeDelete("${congregation.notificationsPath}/$it") })
        }
}

private fun oldNotificationsQuery(cutoff: Instant): String = JsonObject().apply {
    add(
        "structuredQuery",
        JsonObject().apply {
            val collection = JsonObject().apply { addProperty("collectionId", NOTIFICATIONS_SUBCOLLECTION) }
            add("from", JsonArray().apply { add(collection) })
            add(
                "where",
                JsonObject().apply {
                    add(
                        "fieldFilter",
                        JsonObject().apply {
                            add("field", JsonObject().apply { addProperty("fieldPath", CREATED_AT_FIELD) })
                            addProperty("op", "LESS_THAN")
                            add("value", JsonObject().apply { addProperty("timestampValue", cutoff.toString()) })
                        },
                    )
                },
            )
            addProperty("limit", DELETE_LIMIT)
        },
    )
}.toString()
