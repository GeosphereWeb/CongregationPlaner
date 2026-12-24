package de.geosphere.congregationplaner.user.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import de.geosphere.congregationplaner.auth.data.AndroidFirestoreProvider
import de.geosphere.congregationplaner.firestore.awaitResult
import de.geosphere.congregationplaner.firestore.logFirestoreFailure
import de.geosphere.congregationplaner.firestore.observeDocuments
import de.geosphere.congregationplaner.firestore.runFirestoreWrite
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

actual fun createServiceGroupRepository(): ServiceGroupRepository =
    FirestoreServiceGroupRepository(AndroidFirestoreProvider.firestore)

internal class FirestoreServiceGroupRepository(private val firestore: FirebaseFirestore) : ServiceGroupRepository {
    override fun observeServiceGroups(congregation: CongregationRef): Flow<List<ServiceGroup>> =
        observeDocuments(firestore.collection(congregation.serviceGroupsPath), "service group", ::toServiceGroup)

    override fun observeServiceGroup(congregation: CongregationRef, id: String): Flow<ServiceGroup?> = callbackFlow {
        val registration = firestore.collection(congregation.serviceGroupsPath)
            .document(id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logFirestoreFailure("observe service group", error)
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.takeIf { it.exists() }?.let(::toServiceGroup))
            }
        awaitClose { registration.remove() }
    }

    override suspend fun save(congregation: CongregationRef, group: ServiceGroup): Result<ServiceGroup> =
        runFirestoreWrite("save service group") {
            val collection = firestore.collection(congregation.serviceGroupsPath)
            // document() without a path generates a random id.
            val document = if (group.id.isBlank()) collection.document() else collection.document(group.id)
            document.set(mapOf("name" to group.name)).awaitResult()
            group.copy(id = document.id)
        }

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> =
        runFirestoreWrite("delete service group") {
            firestore.collection(congregation.serviceGroupsPath).document(id).delete().awaitResult()
        }
}

private fun toServiceGroup(document: DocumentSnapshot): ServiceGroup =
    ServiceGroup(id = document.id, name = document.getString("name").orEmpty())
