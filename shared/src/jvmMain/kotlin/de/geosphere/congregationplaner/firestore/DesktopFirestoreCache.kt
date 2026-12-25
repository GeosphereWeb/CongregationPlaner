package de.geosphere.congregationplaner.firestore

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Cache of the desktop app for Firestore queries (CP-214). The REST API knows no listeners; instead of reading every
 * query regularly anew (Firestore quota), every query is read once per key and shared by all screens. It is only read
 * again in a new [generation]: after an own write, on "reload" or after [clear]. Queries nobody is currently showing
 * are
 * read only at the next opening.
 *
 * A newly opened call gets the stored state only if it is at most [maxAge] old; otherwise it is read fresh. So actions
 * that read once and then write (`first()`) do not check and change an outdated state, while open screens keep their
 * state without regular polling.
 */
class FirestoreCache(
    private val maxAge: Duration = DEFAULT_MAX_AGE,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val generationFlow = MutableStateFlow(0L)
    val generation: Long get() = generationFlow.value

    private class Entry(val generation: Long, val value: Any?, val loadedAt: TimeMark)

    private val entries = ConcurrentHashMap<String, Entry>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    fun reload() = generationFlow.update { it + 1 }

    internal fun onWrite() = reload()

    /** Forgets all queries, e.g. on sign-out, so that no data of the previous user remains. */
    fun clear() {
        entries.clear()
        reload()
    }

    /** The state of the query [key]; [fetch] runs only if there is none yet for the current generation. */
    @OptIn(ExperimentalCoroutinesApi::class)
    internal fun <T> query(key: String, io: CoroutineDispatcher = Dispatchers.IO, fetch: () -> T): Flow<T> =
        generationFlow.withIndex().mapLatest { (index, generation) -> load(key, generation, index == 0, io, fetch) }

    @Suppress("UNCHECKED_CAST") // A key always belongs to exactly one query and therefore to one type.
    private suspend fun <T> load(
        key: String,
        generation: Long,
        opening: Boolean,
        io: CoroutineDispatcher,
        fetch: () -> T,
    ): T {
        cached(key, generation, opening)?.let { return it.value as T }
        // Screens opened at the same time wait for the first read instead of reading themselves.
        return locks.getOrPut(key) { Mutex() }.withLock {
            cached(key, generation, opening)?.let { return@withLock it.value as T }
            val value = withContext(io) { fetch() }
            entries[key] = Entry(generation, value, timeSource.markNow())
            value
        }
    }

    private fun cached(key: String, generation: Long, opening: Boolean): Entry? = entries[key]?.takeIf {
        it.generation == generation && (!opening || it.loadedAt.elapsedNow() <= maxAge)
    }

    companion object {
        /** As current as the query every 60 s used to be (CP-189). */
        val DEFAULT_MAX_AGE: Duration = 60.seconds
    }
}

/** The cache of the running desktop app. */
object DesktopFirestoreCache {
    private val cache = FirestoreCache()

    val generation: Long get() = cache.generation

    /** "Reload": all shown queries immediately, all others at the next opening. */
    fun reload() = cache.reload()

    internal fun onWrite() = cache.onWrite()

    fun clear() = cache.clear()

    internal fun <T> query(key: String, fetch: () -> T): Flow<T> = cache.query(key, fetch = fetch)
}

/** A Firestore query of the desktop app through the cache; [key] must contain all filters of the query. */
internal fun <T> cachedQuery(key: String, fetch: () -> T): Flow<T> = DesktopFirestoreCache.query(key, fetch)
