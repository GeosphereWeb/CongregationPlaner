package de.geosphere.congregationplaner.release.data

import com.google.gson.JsonObject
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.desktopLiveSource
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.observe
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.parseDocument
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import kotlinx.coroutines.flow.Flow
import java.net.http.HttpClient

actual fun createReleaseRequirementRepository(): ReleaseRequirementRepository =
    FirestoreRestReleaseRequirementRepository(live = desktopLiveSource())

internal class FirestoreRestReleaseRequirementRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : ReleaseRequirementRepository {
    // The version is checked before the sign-in, so requests without a token are allowed.
    private val client = FirestoreRestClient(httpClient, idTokenProvider, signInRequiredMessage = null)

    override fun observe(): Flow<ReleaseRequirement?> = live.observe(
        key = "document:$APP_CONFIG_COLLECTION/$RELEASE_DOCUMENT",
        live = { confirmedDocument(APP_CONFIG_COLLECTION, RELEASE_DOCUMENT) },
        fetch = { client.requestOrNull("GET", documentUrl())?.let(::parseDocument) },
        map = { it?.toReleaseRequirement() },
    )

    override suspend fun save(requirement: ReleaseRequirement): Result<Unit> = runCatchingIo {
        val fields = JsonObject().apply {
            add(MIN_VERSION_FIELD, firestoreString(requirement.minVersion))
            add(DOWNLOAD_URL_FIELD, firestoreString(requirement.downloadUrl))
        }
        // PATCH without an updateMask replaces the document.
        client.request("PATCH", documentUrl(), firestoreFields(fields))
    }.map {}

    private fun documentUrl() = client.documentUrl(APP_CONFIG_COLLECTION, RELEASE_DOCUMENT)
}

private fun FirestoreRestDocument.toReleaseRequirement(): ReleaseRequirement? =
    releaseRequirement(fields.optionalStringField(MIN_VERSION_FIELD), fields.optionalStringField(DOWNLOAD_URL_FIELD))
