package de.geosphere.congregationplaner.user.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import de.geosphere.congregationplaner.auth.data.AndroidFirestoreProvider
import de.geosphere.congregationplaner.firestore.awaitResult
import de.geosphere.congregationplaner.firestore.observeDocuments
import de.geosphere.congregationplaner.firestore.runFirestoreWrite
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

actual fun createAbsenceRepository(): AbsenceRepository = FirestoreAbsenceRepository(AndroidFirestoreProvider.firestore)

internal class FirestoreAbsenceRepository(private val firestore: FirebaseFirestore) : AbsenceRepository {
    override fun observeAll(congregation: CongregationRef): Flow<List<Absence>> =
        observeDocuments(firestore.collection(congregation.absencesPath), "absence", ::toAbsence)
            .map { it.filterNotNull() }

    override fun observeOf(congregation: CongregationRef, memberId: String): Flow<List<Absence>> =
        observeDocuments(memberQuery(congregation, memberId), "absence", ::toAbsence).map { it.filterNotNull() }

    override suspend fun loadOf(congregation: CongregationRef, memberId: String): List<Absence> =
        memberQuery(congregation, memberId).get(Source.SERVER).awaitResult().documents.mapNotNull(::toAbsence)

    override suspend fun add(congregation: CongregationRef, absence: Absence): Result<Absence> =
        runFirestoreWrite("add absence") {
            // document() without a path generates a random id.
            val document = firestore.collection(congregation.absencesPath).document()
            document.set(
                mapOf(
                    ABSENCE_MEMBER_FIELD to absence.memberId,
                    ABSENCE_FROM_FIELD to absence.from.toString(),
                    ABSENCE_TO_FIELD to absence.to.toString(),
                ),
            ).awaitResult()
            absence.copy(id = document.id)
        }

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> =
        runFirestoreWrite("delete absence") {
            firestore.collection(congregation.absencesPath).document(id).delete().awaitResult()
        }

    // The rules let a member list only with this filter.
    private fun memberQuery(congregation: CongregationRef, memberId: String) =
        firestore.collection(congregation.absencesPath).whereEqualTo(ABSENCE_MEMBER_FIELD, memberId)
}

private fun toAbsence(document: DocumentSnapshot): Absence? = absenceOf(
    document.id,
    document.getString(ABSENCE_MEMBER_FIELD),
    document.getString(ABSENCE_FROM_FIELD),
    document.getString(ABSENCE_TO_FIELD),
)
