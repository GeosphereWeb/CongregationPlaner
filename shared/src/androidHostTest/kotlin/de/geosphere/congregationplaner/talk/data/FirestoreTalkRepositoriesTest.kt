package de.geosphere.congregationplaner.talk.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.WriteBatch
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.testing.assertFailure
import de.geosphere.congregationplaner.testing.failedTask
import de.geosphere.congregationplaner.testing.successTask
import de.geosphere.congregationplaner.testing.withMockedLog
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FirestoreTalkRepositoriesTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val firestore = mockk<FirebaseFirestore>()
    private val collection = mockk<CollectionReference>()
    private val reference = mockk<DocumentReference>()
    private val registration = mockk<ListenerRegistration>(relaxed = true)
    private val slot = TalkSlot(
        LocalDate(2026, 10, 25),
        LocalTime(17, 30),
        "kongress",
        "Kongress",
        true,
        12,
        "Der Weg zum Glück",
        "m1",
        "Muster",
        "Max",
        "c1",
        "Alt",
        "Anton",
        confirmed = true,
        note = "Beamer",
    )

    init {
        every { firestore.collection(congregation.talkSchedulePath) } returns collection
        every { firestore.collection(congregation.country.weekEventsPath) } returns collection
        every { firestore.collection(congregation.country.talkCatalogPath) } returns collection
        every { collection.document("2026-10-25") } returns reference
    }

    @Test
    fun `observeYear queries the id range of the year and maps slots`() = runBlocking {
        val lower = slot<Any>()
        val upper = slot<Any>()
        val query = mockk<Query>()
        val ranged = mockk<Query>()
        every { collection.whereGreaterThanOrEqualTo(any<FieldPath>(), capture(lower)) } returns query
        every { query.whereLessThanOrEqualTo(any<FieldPath>(), capture(upper)) } returns ranged
        emitSnapshot(ranged, querySnapshot(slotDocument("2026-10-25"), plainDocument("2026-11-01")), null)

        val slots = FirestoreTalkScheduleRepository(firestore).observeYear(congregation, 2026).first()

        assertEquals(
            listOf(slot, TalkSlot(LocalDate(2026, 11, 1), LocalTime(10, 0))),
            slots,
        )
        assertEquals("2026-01-01", lower.captured)
        assertEquals("2026-12-31", upper.captured)
        verify { registration.remove() }
    }

    @Test
    fun `observeAll reads the whole collection, skips invalid documents and sorts by date`(): Unit = withMockedLog {
        val invalidId = mockk<DocumentSnapshot> { every { id } returns "2026-02-31" }
        emitSnapshot(
            collection,
            querySnapshot(plainDocument("2027-01-03"), invalidId, slotDocument("2026-10-25")),
            null,
        )

        val slots = runBlocking { FirestoreTalkScheduleRepository(firestore).observeAll(congregation).first() }

        assertEquals(listOf(slot, TalkSlot(LocalDate(2027, 1, 3), LocalTime(10, 0))), slots)
        verify { registration.remove() }
    }

    @Test
    fun `observeAll with a first day queries only the ids from it on`() = runBlocking {
        val lower = slot<Any>()
        val query = mockk<Query>()
        every { collection.whereGreaterThanOrEqualTo(any<FieldPath>(), capture(lower)) } returns query
        emitSnapshot(query, querySnapshot(slotDocument("2026-10-25")), null)

        val slots = FirestoreTalkScheduleRepository(firestore).observeAll(congregation, LocalDate(2026, 1, 4)).first()

        assertEquals(listOf(slot), slots)
        assertEquals("2026-01-04", lower.captured)
    }

    @Test
    fun `loadAll reads from the server, skips invalid documents and sorts by date`(): Unit = withMockedLog {
        val invalidId = mockk<DocumentSnapshot> { every { id } returns "2026-02-31" }
        every { collection.get(Source.SERVER) } returns
            successTask(querySnapshot(plainDocument("2027-01-03"), invalidId, slotDocument("2026-10-25")))

        val slots = runBlocking { FirestoreTalkScheduleRepository(firestore).loadAll(congregation) }

        assertEquals(listOf(slot, TalkSlot(LocalDate(2027, 1, 3), LocalTime(10, 0))), slots)
    }

    @Test
    fun `loadAssignmentsOf fails on an unreadable slot instead of dropping it`(): Unit = runBlocking {
        val query = mockk<Query>()
        every { collection.whereEqualTo(any<String>(), "m1") } returns query
        every { query.get(Source.SERVER) } returns successTask(querySnapshot(plainDocument("kaputt")))

        assertFails { FirestoreTalkScheduleRepository(firestore).loadAssignmentsOf(congregation, "m1") }
    }

    @Test
    fun `loadAssignmentsOf reads speaker and chairman slots once each from the server`() = runBlocking {
        val speaking = mockk<Query>()
        val presiding = mockk<Query>()
        every { collection.whereEqualTo("speakerMemberId", "m1") } returns speaking
        every { collection.whereEqualTo("chairmanMemberId", "m1") } returns presiding
        every { speaking.get(Source.SERVER) } returns successTask(querySnapshot(slotDocument("2026-10-25")))
        every { presiding.get(Source.SERVER) } returns
            successTask(querySnapshot(slotDocument("2026-10-25"), plainDocument("2026-01-03")))

        val slots = FirestoreTalkScheduleRepository(firestore).loadAssignmentsOf(congregation, "m1")

        assertEquals(listOf(LocalDate(2026, 1, 3), LocalDate(2026, 10, 25)), slots.map { it.date })
    }

    @Test
    fun `observeWeekEventSlots filters on a set week event and sorts by date`(): Unit = withMockedLog {
        val query = mockk<Query>()
        every { collection.whereNotEqualTo("weekEventId", null) } returns query
        emitSnapshot(query, querySnapshot(slotDocument("2026-10-25"), plainDocument("2026-01-03")), null)

        val slots =
            runBlocking { FirestoreTalkScheduleRepository(firestore).observeWeekEventSlots(congregation).first() }

        assertEquals(listOf(LocalDate(2026, 1, 3), LocalDate(2026, 10, 25)), slots.map { it.date })
        verify { registration.remove() }
    }

    @Test
    fun `saveSlots writes all slots in one batch`() = runBlocking {
        val batch = mockk<WriteBatch>()
        val other = mockk<DocumentReference>()
        every { firestore.batch() } returns batch
        every { collection.document("2026-11-01") } returns other
        every { batch.set(any<DocumentReference>(), any()) } returns batch
        every { batch.commit() } returns successTask<Void?>(null)

        val result = FirestoreTalkScheduleRepository(firestore)
            .saveSlots(congregation, listOf(slot, TalkSlot(LocalDate(2026, 11, 1), LocalTime(10, 0))))

        assertTrue(result.isSuccess)
        verify { batch.set(reference, any()) }
        verify { batch.set(other, any()) }
        verify(exactly = 1) { batch.commit() }
    }

    @Test
    fun `observeYear skips invalid documents and fails on listener errors`(): Unit = withMockedLog {
        val query = mockk<Query>()
        val ranged = mockk<Query>()
        every { collection.whereGreaterThanOrEqualTo(any<FieldPath>(), any()) } returns query
        every { query.whereLessThanOrEqualTo(any<FieldPath>(), any()) } returns ranged
        val invalidId = mockk<DocumentSnapshot> { every { id } returns "2026-02-31" }
        val missingTime = mockk<DocumentSnapshot> {
            every { id } returns "2026-11-01"
            every { getString("time") } returns null
        }
        emitSnapshot(ranged, querySnapshot(invalidId, missingTime, slotDocument("2026-10-25")), null)
        val repository = FirestoreTalkScheduleRepository(firestore)

        runBlocking { assertEquals(listOf(slot), repository.observeYear(congregation, 2026).first()) }

        emitSnapshot(ranged, null, mockk<FirebaseFirestoreException>(relaxed = true))
        runBlocking {
            assertFailsWith<FirebaseFirestoreException> { repository.observeYear(congregation, 2026).first() }
        }
    }

    @Test
    fun `observeYear maps an external speaker and saveSlot writes the snapshot`() = runBlocking {
        val query = mockk<Query>()
        val ranged = mockk<Query>()
        every { collection.whereGreaterThanOrEqualTo(any<FieldPath>(), any()) } returns query
        every { query.whereLessThanOrEqualTo(any<FieldPath>(), any()) } returns ranged
        val external = mockk<DocumentSnapshot> {
            every { id } returns "2026-10-25"
            every { getString("time") } returns "17:30"
            every { getBoolean("talkCancelled") } returns false
            every { getBoolean("confirmed") } returns false
            every { getString("note") } returns null
            every { getString("weekEventId") } returns null
            every { getString("weekEventName") } returns null
            every { getLong("talkNumber") } returns null
            every { getString("talkTitle") } returns null
            every { getString("speakerMemberId") } returns null
            every { getString("speakerLastName") } returns "Extern"
            every { getString("speakerFirstName") } returns "Eva"
            every { getString("chairmanMemberId") } returns null
            every { getString("chairmanLastName") } returns null
            every { getString("chairmanFirstName") } returns null
            every { getString("externalSpeakerId") } returns "e1"
            every { getString("speakerCongregation") } returns "Nord"
            every { getString("requestId") } returns "r1"
        }
        emitSnapshot(ranged, querySnapshot(external), null)
        val repository = FirestoreTalkScheduleRepository(firestore)

        val read = repository.observeYear(congregation, 2026).first().single()
        assertEquals(ExternalSpeaker("e1", "Extern", "Eva", "Nord"), read.externalSpeaker)
        assertEquals("r1", read.requestId)

        val fields = slot<Any>()
        every { reference.set(capture(fields)) } returns successTask<Void?>(null)
        repository.saveSlot(congregation, read)
        val written = fields.captured as Map<*, *>
        assertEquals("e1", written["externalSpeakerId"])
        assertEquals("Nord", written["speakerCongregation"])
        assertEquals("r1", written["requestId"])
    }

    @Test
    fun `saveSlot writes the document under the date`() = runBlocking {
        val fields = slot<Any>()
        every { reference.set(capture(fields)) } returns successTask<Void?>(null)

        assertEquals(slot, FirestoreTalkScheduleRepository(firestore).saveSlot(congregation, slot).getOrThrow())
        assertEquals(
            mapOf(
                "time" to "17:30",
                "talkCancelled" to true,
                "confirmed" to true,
                "note" to "Beamer",
                "weekEventId" to "kongress",
                "weekEventName" to "Kongress",
                "talkNumber" to 12,
                "talkTitle" to "Der Weg zum Glück",
                "speakerMemberId" to "m1",
                "speakerLastName" to "Muster",
                "speakerFirstName" to "Max",
                "chairmanMemberId" to "c1",
                "chairmanLastName" to "Alt",
                "chairmanFirstName" to "Anton",
                "externalSpeakerId" to null,
                "speakerCongregation" to null,
                "requestId" to null,
            ),
            fields.captured,
        )
    }

    @Test
    fun `createMissingSlots reads every day first and writes only the missing ones`() = runBlocking {
        val second = mockk<DocumentReference>()
        every { collection.document("2026-11-01") } returns second
        val transaction = mockk<Transaction>()
        every { transaction.get(reference) } returns mockk<DocumentSnapshot> { every { exists() } returns true }
        every { transaction.get(second) } returns mockk<DocumentSnapshot> { every { exists() } returns false }
        val written = mutableListOf<Pair<DocumentReference, Any>>()
        every { transaction.set(any<DocumentReference>(), any()) } answers {
            written += firstArg<DocumentReference>() to secondArg<Any>()
            transaction
        }
        val function = slot<Transaction.Function<Int>>()
        every { firestore.runTransaction(capture(function)) } answers {
            successTask(function.captured.apply(transaction))
        }
        val free = TalkSlot(LocalDate(2026, 11, 1), LocalTime(17, 30))

        val created = FirestoreTalkScheduleRepository(firestore).createMissingSlots(congregation, listOf(slot, free))

        assertEquals(1, created.getOrThrow())
        assertEquals(listOf(second), written.map { it.first })
        assertEquals("17:30", (written.single().second as Map<*, *>)["time"])
        verify(exactly = 0) { transaction.set(reference, any()) }
        verify(exactly = 0) { reference.set(any()) }
    }

    @Test
    fun `createMissingSlots returns failure when the transaction fails`(): Unit = withMockedLog {
        val error = IllegalStateException("permission denied")
        every { firestore.runTransaction(any<Transaction.Function<Int>>()) } returns failedTask<Int>(error)

        runBlocking {
            assertFailure(
                error,
                FirestoreTalkScheduleRepository(firestore).createMissingSlots(congregation, listOf(slot)),
            )
        }
    }

    @Test
    fun `saveSlot and deleteSlot return failure when firestore rejects the write`(): Unit = withMockedLog {
        val error = IllegalStateException("permission denied")
        every { reference.set(any()) } returns failedTask<Void?>(error)
        every { reference.delete() } returns failedTask<Void?>(error)
        val repository = FirestoreTalkScheduleRepository(firestore)

        runBlocking {
            assertFailure(error, repository.saveSlot(congregation, slot))
            assertFailure(error, repository.deleteSlot(congregation, slot.date))
        }
    }

    @Test
    fun `deleteSlot removes the document of the day`() = runBlocking {
        every { reference.delete() } returns successTask<Void?>(null)

        assertEquals(Unit, FirestoreTalkScheduleRepository(firestore).deleteSlot(congregation, slot.date).getOrThrow())
        verify { reference.delete() }
    }

    @Test
    fun `week events are mapped with defaults for missing fields`() = runBlocking {
        val kongress = mockk<DocumentSnapshot> {
            every { id } returns "kongress"
            every { getString("name") } returns "Kongress"
            every { getBoolean("cancelsTalk") } returns true
        }
        val besuch = mockk<DocumentSnapshot> {
            every { id } returns "besuch"
            every { getString("name") } returns null
            every { getBoolean("cancelsTalk") } returns null
        }
        emitSnapshot(collection, querySnapshot(kongress, besuch), null)

        val events = FirestoreWeekEventRepository(firestore).observeWeekEvents(congregation.country).first()

        assertEquals(listOf(WeekEvent("kongress", "Kongress", true), WeekEvent("besuch", "", false)), events)
    }

    @Test
    fun `talk catalog maps documents and skips ids that are not a talk number`(): Unit = withMockedLog {
        val versions = listOf(
            mapOf("title" to "Der Weg zum Glück", "validTo" to "2026-12-31"),
            mapOf("title" to "Neuer Titel", "validFrom" to "2027-01-01"),
            mapOf("validFrom" to "2027-01-01"),
            "kein Eintrag",
        )
        val valid = catalogDocument("12", versions)
        val empty = catalogDocument("7", emptyList<Any>())
        val missing = catalogDocument("9", null)
        val notANumber = catalogDocument("abc", versions)
        val zero = catalogDocument("0", versions)
        emitSnapshot(collection, querySnapshot(valid, empty, missing, notANumber, zero), null)

        val talks = runBlocking { FirestoreTalkCatalogRepository(firestore).observeTalks(congregation.country).first() }

        assertEquals(
            listOf(
                Talk(
                    12,
                    listOf(
                        TalkVersion("Der Weg zum Glück", validTo = LocalDate(2026, 12, 31)),
                        TalkVersion("Neuer Titel", validFrom = LocalDate(2027, 1, 1)),
                    ),
                ),
            ),
            talks,
        )
    }

    @Test
    fun `talk catalog reads the country pause and ignores a broken one`() {
        val versions = listOf(mapOf("title" to "A"))
        val paused = catalogDocument("12", versions, mapOf("from" to "2027-03-01", "to" to "2027-05-31"))
        val permanent = catalogDocument("13", versions, emptyMap<String, String>())
        val broken = catalogDocument("14", versions, mapOf("from" to "2027-05-31", "to" to "2027-03-01"))
        emitSnapshot(collection, querySnapshot(paused, permanent, broken), null)

        val talks = runBlocking { FirestoreTalkCatalogRepository(firestore).observeTalks(congregation.country).first() }

        assertEquals(
            listOf(TalkPause(LocalDate(2027, 3, 1), LocalDate(2027, 5, 31)), TalkPause(), null),
            talks.map { it.pause },
        )
    }

    @Test
    fun `android factories create the firestore repositories`() {
        mockkStatic(FirebaseFirestore::class)
        try {
            every { FirebaseFirestore.getInstance() } returns mockk(relaxed = true)
            assertIs<FirestoreTalkScheduleRepository>(createTalkScheduleRepository())
            assertIs<FirestoreWeekEventRepository>(createWeekEventRepository())
            assertIs<FirestoreTalkCatalogRepository>(createTalkCatalogRepository())
        } finally {
            unmockkStatic(FirebaseFirestore::class)
        }
    }

    private fun emitSnapshot(target: Any, snapshot: QuerySnapshot?, error: FirebaseFirestoreException?) {
        val listener = slot<EventListener<QuerySnapshot>>()
        val answer = {
            listener.captured.onEvent(snapshot, error)
            registration
        }
        when (target) {
            is Query -> every { target.addSnapshotListener(capture(listener)) } answers { answer() }
            is CollectionReference -> every { target.addSnapshotListener(capture(listener)) } answers { answer() }
        }
    }

    private fun catalogDocument(id: String, versions: Any?, pause: Any? = null): DocumentSnapshot = mockk {
        every { this@mockk.id } returns id
        every { this@mockk.get("versions") } returns versions
        every { this@mockk.get("pause") } returns pause
    }

    private fun querySnapshot(vararg documents: DocumentSnapshot): QuerySnapshot = mockk {
        every { this@mockk.documents } returns documents.toList()
    }

    private fun slotDocument(id: String): DocumentSnapshot = mockk {
        every { this@mockk.id } returns id
        every { getString("time") } returns "17:30"
        every { getBoolean("talkCancelled") } returns true
        every { getBoolean("confirmed") } returns true
        every { getString("note") } returns "Beamer"
        every { getString("weekEventId") } returns "kongress"
        every { getString("weekEventName") } returns "Kongress"
        every { getLong("talkNumber") } returns 12L
        every { getString("talkTitle") } returns "Der Weg zum Glück"
        every { getString("speakerMemberId") } returns "m1"
        every { getString("speakerLastName") } returns "Muster"
        every { getString("speakerFirstName") } returns "Max"
        every { getString("chairmanMemberId") } returns "c1"
        every { getString("chairmanLastName") } returns "Alt"
        every { getString("chairmanFirstName") } returns "Anton"
        every { getString("externalSpeakerId") } returns null
        every { getString("speakerCongregation") } returns null
        every { getString("requestId") } returns null
    }

    // A slot without an event; missing fields get their defaults.
    private fun plainDocument(id: String): DocumentSnapshot = mockk {
        every { this@mockk.id } returns id
        every { getString("time") } returns "10:00"
        every { getBoolean("talkCancelled") } returns null
        every { getBoolean("confirmed") } returns null
        every { getString("note") } returns null
        every { getString("weekEventId") } returns null
        every { getString("weekEventName") } returns null
        every { getLong("talkNumber") } returns null
        every { getString("talkTitle") } returns null
        every { getString("speakerMemberId") } returns null
        every { getString("speakerLastName") } returns null
        every { getString("speakerFirstName") } returns null
        every { getString("chairmanMemberId") } returns null
        every { getString("chairmanLastName") } returns null
        every { getString("chairmanFirstName") } returns null
        every { getString("externalSpeakerId") } returns null
        every { getString("speakerCongregation") } returns null
        every { getString("requestId") } returns null
    }

    @Test
    fun `setConfirmed updates only the confirmed field of the day`(): Unit = withMockedLog {
        val fields = slot<Map<String, Any>>()
        every { reference.update(capture(fields)) } returns successTask<Void?>(null)
        val repository = FirestoreTalkScheduleRepository(firestore)

        runBlocking { repository.setConfirmed(congregation, slot.date, true).getOrThrow() }
        assertEquals(mapOf("confirmed" to true), fields.captured)

        val error = IllegalStateException("denied")
        every { reference.update(any<Map<String, Any>>()) } returns failedTask(error)
        runBlocking { assertFailure(error, repository.setConfirmed(congregation, slot.date, false)) }
    }
}
