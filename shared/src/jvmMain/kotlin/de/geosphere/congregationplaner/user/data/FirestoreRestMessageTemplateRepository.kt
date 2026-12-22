package de.geosphere.congregationplaner.user.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.booleanField
import de.geosphere.congregationplaner.firestore.desktopLiveSource
import de.geosphere.congregationplaner.firestore.firestoreBoolean
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.observeDocument
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.repository.MessageTemplateRepository
import kotlinx.coroutines.flow.Flow
import java.net.http.HttpClient

actual fun createMessageTemplateRepository(): MessageTemplateRepository =
    FirestoreRestMessageTemplateRepository(live = desktopLiveSource())

internal class FirestoreRestMessageTemplateRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : MessageTemplateRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing user data.")

    override fun observeTemplates(congregation: CongregationRef, uid: String): Flow<List<MessageTemplate>> =
        live.observeDocument(client, congregation.memberSettingsPath(uid), MESSAGE_TEMPLATES_DOCUMENT_ID) { document ->
            document?.fields?.templates().orEmpty()
        }

    override suspend fun saveTemplates(
        congregation: CongregationRef,
        uid: String,
        templates: List<MessageTemplate>,
    ): Result<Unit> = runCatchingIo {
        // PATCH ohne updateMask legt das Dokument an oder ersetzt es vollständig.
        val values = JsonArray().apply {
            templates.forEach { template ->
                val fields = JsonObject().apply {
                    add("name", firestoreString(template.name))
                    add("text", firestoreString(template.text))
                    add("attachCalendar", firestoreBoolean(template.attachCalendar))
                }
                add(JsonObject().apply { add("mapValue", JsonObject().apply { add("fields", fields) }) })
            }
        }
        val fields = JsonObject().apply {
            add("templates", JsonObject().apply { add("arrayValue", JsonObject().apply { add("values", values) }) })
        }
        client.request("PATCH", documentUrl(congregation, uid), firestoreFields(fields))
        Unit
    }

    private fun documentUrl(congregation: CongregationRef, uid: String): String =
        client.documentUrl(congregation.memberSettingsPath(uid), MESSAGE_TEMPLATES_DOCUMENT_ID)
}

// Einträge ohne Name oder Text werden übersprungen.
private fun JsonObject.templates(): List<MessageTemplate> = get("templates")?.takeIf { it.isJsonObject }?.asJsonObject
    ?.getAsJsonObject("arrayValue")
    ?.getAsJsonArray("values")
    ?.mapNotNull { value ->
        val fields = value.asJsonObject.getAsJsonObject("mapValue")?.getAsJsonObject("fields")
        val name = fields?.optionalStringField("name")
        val text = fields?.optionalStringField("text")
        val attachCalendar = fields?.booleanField("attachCalendar") ?: false
        if (name != null && text != null) MessageTemplate(name, text, attachCalendar) else null
    }
    .orEmpty()
