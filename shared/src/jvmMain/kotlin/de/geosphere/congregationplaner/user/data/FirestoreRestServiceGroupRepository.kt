package de.geosphere.congregationplaner.user.data

import com.google.gson.JsonObject
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.desktopLiveSource
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.observeCollection
import de.geosphere.congregationplaner.firestore.observeDocument
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.parseDocument
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import kotlinx.coroutines.flow.Flow
import java.net.http.HttpClient

actual fun createServiceGroupRepository(): ServiceGroupRepository =
    FirestoreRestServiceGroupRepository(live = desktopLiveSource())

internal class FirestoreRestServiceGroupRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : ServiceGroupRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing service groups.")

    override fun observeServiceGroups(congregation: CongregationRef): Flow<List<ServiceGroup>> =
        live.observeCollection(client, congregation.serviceGroupsPath) { documents ->
            documents.map { it.toServiceGroup() }
        }

    override fun observeServiceGroup(congregation: CongregationRef, id: String): Flow<ServiceGroup?> =
        live.observeDocument(client, congregation.serviceGroupsPath, id) { it?.toServiceGroup() }

    override suspend fun save(congregation: CongregationRef, group: ServiceGroup): Result<ServiceGroup> =
        runCatchingIo {
            val body = firestoreFields(JsonObject().apply { add("name", firestoreString(group.name)) })
            if (group.id.isBlank()) {
                // Without a documentId Firestore generates a random id.
                val url = client.collectionUrl(congregation.serviceGroupsPath)
                group.copy(id = parseDocument(client.request("POST", url, body)).id)
            } else {
                // PATCH without an updateMask replaces the document.
                client.request("PATCH", client.documentUrl(congregation.serviceGroupsPath, group.id), body)
                group
            }
        }

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> = runCatchingIo {
        client.request("DELETE", client.documentUrl(congregation.serviceGroupsPath, id))
    }.map {}
}

private fun FirestoreRestDocument.toServiceGroup(): ServiceGroup =
    ServiceGroup(id = id, name = fields.optionalStringField("name").orEmpty())
