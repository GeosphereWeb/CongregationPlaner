package de.geosphere.congregationplaner.release.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import de.geosphere.congregationplaner.auth.data.AndroidFirestoreProvider
import de.geosphere.congregationplaner.firestore.awaitResult
import de.geosphere.congregationplaner.firestore.logFirestoreFailure
import de.geosphere.congregationplaner.firestore.runFirestoreWrite
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

actual fun createReleaseRequirementRepository(): ReleaseRequirementRepository =
    FirestoreReleaseRequirementRepository(AndroidFirestoreProvider.firestore)

internal class FirestoreReleaseRequirementRepository(private val firestore: FirebaseFirestore) :
    ReleaseRequirementRepository {
    private val document get() = firestore.collection(APP_CONFIG_COLLECTION).document(RELEASE_DOCUMENT)

    // Metadata changes are included because the server may only confirm what the local cache already claimed.
    override fun observe(): Flow<ReleaseRequirement?> = callbackFlow {
        val registration = document.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                logFirestoreFailure("observe required app version", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot == null || (!snapshot.exists() && snapshot.metadata.isFromCache)) return@addSnapshotListener
            // Not getString: it throws for other types, and an exception in the listener would crash the app.
            val minVersion = snapshot.get(MIN_VERSION_FIELD) as? String
            val downloadUrl = snapshot.get(DOWNLOAD_URL_FIELD) as? String
            trySend(releaseRequirement(minVersion, downloadUrl))
        }
        awaitClose { registration.remove() }
    }

    override suspend fun save(requirement: ReleaseRequirement): Result<Unit> =
        runFirestoreWrite("save required app version") {
            document.set(
                mapOf(MIN_VERSION_FIELD to requirement.minVersion, DOWNLOAD_URL_FIELD to requirement.downloadUrl),
            ).awaitResult()
        }.map {}
}
