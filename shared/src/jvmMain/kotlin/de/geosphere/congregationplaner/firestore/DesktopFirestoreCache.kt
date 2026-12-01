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
 * Zwischenspeicher der Desktop-App für Firestore-Abfragen (CP-214). Die REST-API kennt keine Listener; statt jede
 * Abfrage regelmäßig ganz neu zu lesen (Firestore-Kontingent), wird jede Abfrage je Schlüssel einmal gelesen und von
 * allen Bildschirmen geteilt. Neu gelesen wird nur in einer neuen [generation]: nach einem eigenen Schreibzugriff,
 * bei „Neu laden“ oder nach [clear]. Abfragen, die gerade niemand anzeigt, werden erst beim nächsten Öffnen gelesen.
 *
 * Ein neu geöffneter Abruf bekommt den gespeicherten Stand nur, wenn er höchstens [maxAge] alt ist; sonst wird frisch
 * gelesen. So prüfen und ändern Aktionen, die einmal lesen und dann schreiben (`first()`), keinen veralteten Stand,
 * während offene Bildschirme ihren Stand ohne regelmäßiges Abfragen behalten.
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

    /** Vergisst alle Abfragen, z. B. beim Abmelden, damit keine Daten des vorherigen Nutzers stehen bleiben. */
    fun clear() {
        entries.clear()
        reload()
    }

    /** Der Stand der Abfrage [key]; [fetch] läuft nur, wenn es für die aktuelle Generation noch keinen gibt. */
    @OptIn(ExperimentalCoroutinesApi::class)
    internal fun <T> query(key: String, io: CoroutineDispatcher = Dispatchers.IO, fetch: () -> T): Flow<T> =
        generationFlow.withIndex().mapLatest { (index, generation) -> load(key, generation, index == 0, io, fetch) }

    @Suppress("UNCHECKED_CAST") // Ein Schlüssel gehört immer zu genau einer Abfrage und damit zu einem Typ.
    private suspend fun <T> load(
        key: String,
        generation: Long,
        opening: Boolean,
        io: CoroutineDispatcher,
        fetch: () -> T,
    ): T {
        cached(key, generation, opening)?.let { return it.value as T }
        // Gleichzeitig geöffnete Bildschirme warten auf das erste Lesen, statt selbst zu lesen.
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
        /** So aktuell wie früher die Abfrage alle 60 s (CP-189). */
        val DEFAULT_MAX_AGE: Duration = 60.seconds
    }
}

/** Der Zwischenspeicher der laufenden Desktop-App. */
object DesktopFirestoreCache {
    private val cache = FirestoreCache()

    val generation: Long get() = cache.generation

    /** „Neu laden“: alle angezeigten Abfragen sofort, alle anderen beim nächsten Öffnen. */
    fun reload() = cache.reload()

    internal fun onWrite() = cache.onWrite()

    fun clear() = cache.clear()

    internal fun <T> query(key: String, fetch: () -> T): Flow<T> = cache.query(key, fetch = fetch)
}

/** Eine Firestore-Abfrage der Desktop-App über den Zwischenspeicher; [key] muss alle Filter der Abfrage enthalten. */
internal fun <T> cachedQuery(key: String, fetch: () -> T): Flow<T> = DesktopFirestoreCache.query(key, fetch)
