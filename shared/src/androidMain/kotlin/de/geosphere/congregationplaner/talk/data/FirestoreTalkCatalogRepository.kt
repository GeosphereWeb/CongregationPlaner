package de.geosphere.congregationplaner.talk.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import de.geosphere.congregationplaner.auth.data.AndroidFirestoreProvider
import de.geosphere.congregationplaner.firestore.awaitResult
import de.geosphere.congregationplaner.firestore.logFirestoreFailure
import de.geosphere.congregationplaner.firestore.observeDocuments
import de.geosphere.congregationplaner.firestore.runFirestoreCatching
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

actual fun createTalkCatalogRepository(): TalkCatalogRepository =
    FirestoreTalkCatalogRepository(AndroidFirestoreProvider.firestore)

internal class FirestoreTalkCatalogRepository(private val firestore: FirebaseFirestore) : TalkCatalogRepository {
    override fun observeTalks(country: CountryRef): Flow<List<Talk>> =
        observeDocuments(firestore.collection(country.talkCatalogPath), "talk", ::toTalkOrNull)
            .map { it.filterNotNull() }

    override suspend fun save(country: CountryRef, talk: Talk): Result<Talk> = runFirestoreCatching("save talk") {
        firestore.collection(country.talkCatalogPath).document(talk.number.toString())
            .set(
                mapOf(
                    "versions" to talk.versions.map { version ->
                        buildMap {
                            put("title", version.title)
                            version.validFrom?.let { put("validFrom", it.toString()) }
                            version.validTo?.let { put("validTo", it.toString()) }
                        }
                    },
                ),
                // Merge keeps the country's pause, which only setPause writes.
                SetOptions.merge(),
            )
            .awaitResult()
        talk
    }

    override suspend fun setPause(country: CountryRef, number: Int, pause: TalkPause?): Result<Unit> =
        runFirestoreCatching("set talk pause") {
            val value: Any = pause?.let {
                buildMap {
                    it.from?.let { from -> put(PAUSE_FROM_FIELD, from.toString()) }
                    it.to?.let { to -> put(PAUSE_TO_FIELD, to.toString()) }
                }
            } ?: FieldValue.delete()
            firestore.collection(country.talkCatalogPath).document(number.toString())
                .update(mapOf(PAUSE_FIELD to value))
                .awaitResult()
        }

    override suspend fun delete(country: CountryRef, number: Int): Result<Unit> = runFirestoreCatching("delete talk") {
        firestore.collection(country.talkCatalogPath).document(number.toString()).delete().awaitResult()
    }
}

// Ein Dokument ohne gültige Nummer als ID wird übersprungen, damit es nicht die ganze Liste blockiert.
private fun toTalkOrNull(document: DocumentSnapshot): Talk? {
    val number = document.id.toIntOrNull()?.takeIf { it >= 1 }
    if (number == null) {
        logFirestoreFailure("parse talk ${document.id}", IllegalArgumentException("Talk id must be a number."))
        return null
    }
    val versions = (document.get("versions") as? List<*>).orEmpty().mapNotNull { version ->
        (version as? Map<*, *>)?.let {
            talkVersionOrNull(it["title"] as? String, it["validFrom"] as? String, it["validTo"] as? String)
        }
    }
    val pause = (document.get(PAUSE_FIELD) as? Map<*, *>)?.let {
        parseTalkPause(it[PAUSE_FROM_FIELD] as? String, it[PAUSE_TO_FIELD] as? String)
    }
    return versions.takeIf { it.isNotEmpty() }?.let { Talk(number, it, pause = pause) }
}
