package de.geosphere.congregationplaner.firestore

import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopFirestoreCacheTest {
    private val cache = FirestoreCache()
    private var reads = 0

    private fun read(): Int = ++reads

    @Test
    fun `a query is read once and shared by every collector`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        val a = launch { cache.query("k", io, ::read).collect { first += it } }
        val b = launch { cache.query("k", io, ::read).collect { second += it } }

        assertEquals(1, reads)
        assertEquals(listOf(1), first)
        assertEquals(listOf(1), second)
        a.cancel()
        b.cancel()
    }

    @Test
    fun `opening the same query again reads nothing`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        assertEquals(1, cache.query("k", io, ::read).first())

        assertEquals(1, cache.query("k", io, ::read).first())
        assertEquals(1, reads)
    }

    @Test
    fun `an own write reads the collected queries again`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        val values = mutableListOf<Int>()
        val job = launch { cache.query("k", io, ::read).collect { values += it } }

        cache.onWrite()

        assertEquals(listOf(1, 2), values)
        job.cancel()
    }

    @Test
    fun `a query not collected during a write is read when opened again`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        cache.query("k", io, ::read).first()

        cache.onWrite()
        assertEquals(1, reads)

        assertEquals(2, cache.query("k", io, ::read).first())
    }

    @Test
    fun `reload reads again like a write`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        cache.query("k", io, ::read).first()

        cache.reload()

        assertEquals(2, cache.query("k", io, ::read).first())
    }

    @Test
    fun `a failed read is not cached and the next reload tries again`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        assertFailsWith<IllegalStateException> { cache.query<Int>("k", io) { error("Quota exceeded") }.first() }

        assertEquals(1, cache.query("k", io, ::read).first())
    }

    @Test
    fun `clear forgets every query`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        cache.query("a", io, ::read).first()
        cache.query("b", io, ::read).first()

        cache.clear()

        assertEquals(3, cache.query("a", io, ::read).first())
    }

    @Test
    fun `different keys are read separately`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)

        assertEquals(1, cache.query("year=2026", io, ::read).first())
        assertEquals(2, cache.query("year=2027", io, ::read).first())
    }

    @Test
    fun `a write during a read leads to one more read`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val values = mutableListOf<Int>()
        val job = launch {
            cache.query("k") {
                val n = read()
                if (n == 1) runBlocking { gate.await() }
                n
            }.collect { values += it }
        }
        while (reads == 0) kotlinx.coroutines.yield()

        cache.onWrite()
        gate.complete(Unit)
        while (values.lastOrNull() != 2) kotlinx.coroutines.yield()

        assertEquals(2, values.last())
        job.cancel()
    }

    @Test
    fun `writes signal a refresh but reads do not`() {
        FakeFirestoreRestServer { FakeResponse(200, "{}") }.use { server ->
            withFirestoreRestConfig(server) {
                val client = FirestoreRestClient(FirestoreRestClient.defaultHttpClient(), { "token" }, null)
                val before = DesktopFirestoreCache.generation

                client.request("GET", client.collectionUrl("a"))
                client.request("POST", "${client.collectionUrl("a")}:runQuery", "{}")
                client.request("POST", "${client.collectionUrl("a")}:runAggregationQuery", "{}")
                assertEquals(before, DesktopFirestoreCache.generation)

                client.request("PATCH", client.documentUrl("a", "b"), "{}")
                client.commit(emptyList())
                assertTrue(DesktopFirestoreCache.generation >= before + 2)
            }
        }
    }

    @Test
    fun `a query opened again after the maximum age is read fresh`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        val time = TestTimeSource()
        val aging = FirestoreCache(maxAge = 60.seconds, timeSource = time)
        aging.query("k", io, ::read).first()

        time += 59.seconds
        assertEquals(1, aging.query("k", io, ::read).first())

        time += 2.seconds
        assertEquals(2, aging.query("k", io, ::read).first())
    }

    @Test
    fun `an open collector keeps its value however old it gets`() = runTest(UnconfinedTestDispatcher()) {
        val io = UnconfinedTestDispatcher(testScheduler)
        val time = TestTimeSource()
        val aging = FirestoreCache(maxAge = 60.seconds, timeSource = time)
        val values = mutableListOf<Int>()
        val job = launch { aging.query("k", io, ::read).collect { values += it } }

        time += 10.minutes

        assertEquals(listOf(1), values)
        job.cancel()
    }
}
