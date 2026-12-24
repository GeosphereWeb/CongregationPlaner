package de.geosphere.congregationplaner.testing

import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Liefert für jede Live-Abfrage [documents] (Einzeldokument: das erste) und merkt sich, was abgefragt wurde. */
internal class FakeDesktopLiveSource(private val documents: List<FirestoreRestDocument> = emptyList()) :
    DesktopLiveSource {
    val requests = mutableListOf<String>()

    override fun collection(path: String, idRange: ClosedRange<String>?): Flow<List<FirestoreRestDocument>> {
        requests += "collection $path $idRange"
        return flowOf(documents)
    }

    override fun arrayContainsAny(
        path: String,
        field: String,
        values: List<String>,
    ): Flow<List<FirestoreRestDocument>> {
        requests += "arrayContainsAny $path $field $values"
        return flowOf(documents)
    }

    override fun equalTo(path: String, field: String, value: String): Flow<List<FirestoreRestDocument>> {
        requests += "equalTo $path $field $value"
        return flowOf(documents)
    }

    override fun notNull(path: String, field: String): Flow<List<FirestoreRestDocument>> {
        requests += "notNull $path $field"
        return flowOf(documents)
    }

    override fun document(path: String, id: String): Flow<FirestoreRestDocument?> {
        requests += "document $path $id"
        return flowOf(documents.firstOrNull())
    }

    override fun confirmedDocument(path: String, id: String): Flow<FirestoreRestDocument?> {
        requests += "confirmedDocument $path $id"
        return flowOf(documents.firstOrNull())
    }
}
