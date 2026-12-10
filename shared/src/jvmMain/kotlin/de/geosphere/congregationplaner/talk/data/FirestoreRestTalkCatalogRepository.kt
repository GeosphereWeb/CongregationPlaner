package de.geosphere.congregationplaner.talk.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.observeCollection
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import kotlinx.coroutines.flow.Flow
import java.net.http.HttpClient

internal class FirestoreRestTalkCatalogRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : TalkCatalogRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing the talk list.")

    // Ein Dokument ohne gültige Nummer als ID wird übersprungen, damit es nicht die ganze Liste blockiert.
    override fun observeTalks(country: CountryRef): Flow<List<Talk>> =
        live.observeCollection(client, country.talkCatalogPath) { documents -> talksOf(documents) }

    private fun talksOf(documents: List<FirestoreRestDocument>): List<Talk> = documents.mapNotNull { document ->
        document.id.toIntOrNull()?.takeIf { it >= 1 }?.let { number ->
            document.fields.versions().takeIf { it.isNotEmpty() }?.let { Talk(number, it) }
        }
    }

    override suspend fun save(country: CountryRef, talk: Talk): Result<Talk> = runCatchingIo {
        val versions = JsonArray().apply {
            talk.versions.forEach { version ->
                val fields = JsonObject().apply {
                    add("title", firestoreString(version.title))
                    version.validFrom?.let { add("validFrom", firestoreString(it.toString())) }
                    version.validTo?.let { add("validTo", firestoreString(it.toString())) }
                }
                add(JsonObject().apply { add("mapValue", JsonObject().apply { add("fields", fields) }) })
            }
        }
        val body = firestoreFields(
            JsonObject().apply {
                add(
                    "versions",
                    JsonObject().apply {
                        add("arrayValue", JsonObject().apply { add("values", versions) })
                    },
                )
            },
        )
        client.request("PATCH", client.documentUrl(country.talkCatalogPath, talk.number.toString()), body)
        talk
    }

    override suspend fun delete(country: CountryRef, number: Int): Result<Unit> = runCatchingIo {
        client.request("DELETE", client.documentUrl(country.talkCatalogPath, number.toString()))
    }.map {}
}

private fun JsonObject.versions(): List<TalkVersion> = get("versions")?.takeIf { it.isJsonObject }
    ?.asJsonObject
    ?.getAsJsonObject("arrayValue")
    ?.getAsJsonArray("values")
    ?.mapNotNull { value ->
        value.asJsonObject.getAsJsonObject("mapValue")?.getAsJsonObject("fields")?.let { fields ->
            talkVersionOrNull(
                fields.optionalStringField("title"),
                fields.optionalStringField("validFrom"),
                fields.optionalStringField("validTo"),
            )
        }
    }
    .orEmpty()
