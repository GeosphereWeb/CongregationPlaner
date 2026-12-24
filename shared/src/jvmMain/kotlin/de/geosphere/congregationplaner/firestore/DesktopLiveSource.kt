package de.geosphere.congregationplaner.firestore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Echte Firestore-Listener der Desktop-App (ADR-0042, CP-219). Jede Abfrage entspricht genau der REST-Abfrage, die
 * sie ersetzt, damit dieselben Rules greifen; die Dokumente kommen im REST-Format, damit die vorhandenen Leser
 * gelten. Repositories bekommen `null`, wenn die Listener abgeschaltet sind: dann lesen sie REST mit Zwischenspeicher.
 */
internal interface DesktopLiveSource {
    /** Die Dokumente der Collection [path], auf Wunsch auf die IDs in [idRange] begrenzt. */
    fun collection(path: String, idRange: ClosedRange<String>? = null): Flow<List<FirestoreRestDocument>>

    /** Die Dokumente der Collection [path], deren Liste [field] einen der [values] enthält. */
    fun arrayContainsAny(path: String, field: String, values: List<String>): Flow<List<FirestoreRestDocument>>

    /** Die Dokumente der Collection [path], deren [field] gleich [value] ist. */
    fun equalTo(path: String, field: String, value: String): Flow<List<FirestoreRestDocument>>

    /** Die Dokumente der Collection [path], in denen [field] gesetzt ist. */
    fun notNull(path: String, field: String): Flow<List<FirestoreRestDocument>>

    /** Das Dokument [id] in [path]; `null`, solange es nicht existiert. */
    fun document(path: String, id: String): Flow<FirestoreRestDocument?>

    /** Like [document], but null only once the server confirms that it is missing; offline nothing is emitted. */
    fun confirmedDocument(path: String, id: String): Flow<FirestoreRestDocument?>
}

/** Die Live-Quelle der laufenden Desktop-App; `null`, wenn `FIREBASE_LIVE_LISTENERS=false` sie abschaltet. */
internal fun desktopLiveSource(): DesktopLiveSource? = DesktopLiveFirestore.takeIf { it.enabled }

/** Live über [live], sonst REST über [fetch] mit Zwischenspeicher unter [key]; beide Wege laufen durch [map]. */
internal fun <D, T> DesktopLiveSource?.observe(
    key: String,
    live: DesktopLiveSource.() -> Flow<D>,
    fetch: () -> D,
    map: (D) -> T,
): Flow<T> = this?.live()?.map(map) ?: cachedQuery(key) { map(fetch()) }

/** Die ganze Collection [path], live oder per REST. */
internal fun <T> DesktopLiveSource?.observeCollection(
    client: FirestoreRestClient,
    path: String,
    map: (List<FirestoreRestDocument>) -> T,
): Flow<T> = observe("collection:$path", { collection(path) }, { client.listAllDocuments(path) }, map)

/** Das Dokument [id] in [path], live oder per REST; `null`, wenn es fehlt. */
internal fun <T> DesktopLiveSource?.observeDocument(
    client: FirestoreRestClient,
    path: String,
    id: String,
    map: (FirestoreRestDocument?) -> T,
): Flow<T> = observe(
    "document:$path/$id",
    { document(path, id) },
    { client.requestOrNull("GET", client.documentUrl(path, id))?.let(::parseDocument) },
    map,
)
