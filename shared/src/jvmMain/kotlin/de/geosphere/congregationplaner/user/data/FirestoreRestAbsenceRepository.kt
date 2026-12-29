package de.geosphere.congregationplaner.user.data

import com.google.gson.JsonObject
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.desktopLiveSource
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.observe
import de.geosphere.congregationplaner.firestore.observeCollection
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.parseDocument
import de.geosphere.congregationplaner.firestore.queryEquals
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.net.http.HttpClient

actual fun createAbsenceRepository(): AbsenceRepository = FirestoreRestAbsenceRepository(live = desktopLiveSource())

internal class FirestoreRestAbsenceRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : AbsenceRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing absences.")

    override fun observeAll(congregation: CongregationRef): Flow<List<Absence>> =
        live.observeCollection(client, congregation.absencesPath) { it.toAbsences() }

    override fun observeOf(congregation: CongregationRef, memberId: String): Flow<List<Absence>> = live.observe(
        "absences:$congregation:$memberId",
        { equalTo(congregation.absencesPath, ABSENCE_MEMBER_FIELD, memberId) },
        { query(congregation, memberId) },
    ) { it.toAbsences() }

    // Always REST: a live listener may first deliver only what is already in memory.
    override suspend fun loadOf(congregation: CongregationRef, memberId: String): List<Absence> =
        withContext(Dispatchers.IO) { query(congregation, memberId).toAbsences() }

    override suspend fun add(congregation: CongregationRef, absence: Absence): Result<Absence> = runCatchingIo {
        val body = firestoreFields(
            JsonObject().apply {
                add(ABSENCE_MEMBER_FIELD, firestoreString(absence.memberId))
                add(ABSENCE_FROM_FIELD, firestoreString(absence.from.toString()))
                add(ABSENCE_TO_FIELD, firestoreString(absence.to.toString()))
            },
        )
        // Without a documentId Firestore generates a random id.
        val url = client.collectionUrl(congregation.absencesPath)
        absence.copy(id = parseDocument(client.request("POST", url, body)).id)
    }

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> = runCatchingIo {
        client.request("DELETE", client.documentUrl(congregation.absencesPath, id))
    }.map {}

    private fun query(congregation: CongregationRef, memberId: String): List<FirestoreRestDocument> =
        client.queryEquals(congregation.documentPath, ABSENCES_SUBCOLLECTION, ABSENCE_MEMBER_FIELD, memberId)
}

private fun List<FirestoreRestDocument>.toAbsences(): List<Absence> = mapNotNull {
    absenceOf(
        it.id,
        it.fields.optionalStringField(ABSENCE_MEMBER_FIELD),
        it.fields.optionalStringField(ABSENCE_FROM_FIELD),
        it.fields.optionalStringField(ABSENCE_TO_FIELD),
    )
}
