package de.geosphere.congregationplaner.firestore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Real Firestore listeners of the desktop app (ADR-0042, CP-219). Every query corresponds exactly to the REST query it
 * replaces so that the same rules apply; the documents come in REST format so that the existing readers apply.
 * Repositories get `null` if the listeners are switched off: then they read REST with cache.
 */
internal interface DesktopLiveSource {
    /** The documents of the collection [path], optionally limited to the IDs in [idRange]. */
    fun collection(path: String, idRange: ClosedRange<String>? = null): Flow<List<FirestoreRestDocument>>

    /** The documents of the collection [path] whose list [field] contains one of the [values]. */
    fun arrayContainsAny(path: String, field: String, values: List<String>): Flow<List<FirestoreRestDocument>>

    /** The documents of the collection [path] whose [field] equals [value]. */
    fun equalTo(path: String, field: String, value: String): Flow<List<FirestoreRestDocument>>

    /** The documents of the collection [path] in which [field] is set. */
    fun notNull(path: String, field: String): Flow<List<FirestoreRestDocument>>

    /** The document [id] in [path]; `null` while it does not exist. */
    fun document(path: String, id: String): Flow<FirestoreRestDocument?>

    /** Like [document], but null only once the server confirms that it is missing; offline nothing is emitted. */
    fun confirmedDocument(path: String, id: String): Flow<FirestoreRestDocument?>
}

/** The live source of the running desktop app; `null` if `FIREBASE_LIVE_LISTENERS=false` switches it off. */
internal fun desktopLiveSource(): DesktopLiveSource? = DesktopLiveFirestore.takeIf { it.enabled }

/** Live via [live], otherwise REST via [fetch] with cache under [key]; both ways run through [map]. */
internal fun <D, T> DesktopLiveSource?.observe(
    key: String,
    live: DesktopLiveSource.() -> Flow<D>,
    fetch: () -> D,
    map: (D) -> T,
): Flow<T> = this?.live()?.map(map) ?: cachedQuery(key) { map(fetch()) }

/** The whole collection [path], live or via REST. */
internal fun <T> DesktopLiveSource?.observeCollection(
    client: FirestoreRestClient,
    path: String,
    map: (List<FirestoreRestDocument>) -> T,
): Flow<T> = observe("collection:$path", { collection(path) }, { client.listAllDocuments(path) }, map)

/** The document [id] in [path], live or via REST; `null` if it is missing. */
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
