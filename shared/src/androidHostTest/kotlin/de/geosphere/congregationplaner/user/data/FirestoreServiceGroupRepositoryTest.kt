package de.geosphere.congregationplaner.user.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.testing.assertFailure
import de.geosphere.congregationplaner.testing.failedTask
import de.geosphere.congregationplaner.testing.successTask
import de.geosphere.congregationplaner.testing.withMockedLog
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class FirestoreServiceGroupRepositoryTest {
    private val firestore = mockk<FirebaseFirestore>()
    private val collection = mockk<CollectionReference>()
    private val document = mockk<DocumentReference> { every { id } returns "g1" }
    private val registration = mockk<ListenerRegistration>(relaxed = true)
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val repository = FirestoreServiceGroupRepository(firestore)
    private val north = ServiceGroup("g1", "Gruppe Nord")

    init {
        every { firestore.collection(congregation.serviceGroupsPath) } returns collection
        every { collection.document("g1") } returns document
    }

    @Test
    fun `observe maps all groups`() = runBlocking {
        val listener = slot<EventListener<QuerySnapshot>>()
        val snapshot = mockk<QuerySnapshot> { every { documents } returns listOf(snapshot("Gruppe Nord")) }
        every { collection.addSnapshotListener(capture(listener)) } answers {
            listener.captured.onEvent(snapshot, null)
            registration
        }

        assertEquals(listOf(north), repository.observeServiceGroups(congregation).first())
        verify { registration.remove() }
    }

    @Test
    fun `a single group is read by its id and is null while missing`() = runBlocking {
        emit(snapshot("Gruppe Nord"), null)
        assertEquals(north, repository.observeServiceGroup(congregation, "g1").first())

        emit(mockk { every { exists() } returns false }, null)
        assertNull(repository.observeServiceGroup(congregation, "g1").first())
        verify { registration.remove() }
    }

    @Test
    fun `a listener error of a single group is reported`(): Unit = withMockedLog {
        emit(null, mockk<FirebaseFirestoreException>(relaxed = true))

        runBlocking {
            assertFailsWith<FirebaseFirestoreException> {
                repository.observeServiceGroup(congregation, "g1").first()
            }
        }
    }

    @Test
    fun `save creates a document with a generated id or overwrites an existing one`() = runBlocking {
        val fields = slot<Any>()
        val created = mockk<DocumentReference> { every { id } returns "auto1" }
        every { collection.document() } returns created
        every { created.set(capture(fields)) } returns successTask<Void?>(null)
        every { document.set(any()) } returns successTask<Void?>(null)

        assertEquals(north.copy(id = "auto1"), repository.save(congregation, north.copy(id = "")).getOrThrow())
        assertEquals(mapOf("name" to "Gruppe Nord"), fields.captured)
        assertEquals(north, repository.save(congregation, north).getOrThrow())
        verify { document.set(any()) }
    }

    @Test
    fun `delete removes the document and failures are reported`(): Unit = withMockedLog {
        val error = IllegalStateException("permission denied")
        every { document.delete() } returns successTask<Void?>(null)
        runBlocking { assertEquals(Unit, repository.delete(congregation, "g1").getOrThrow()) }

        every { document.delete() } returns failedTask<Void?>(error)
        every { document.set(any()) } returns failedTask<Void?>(error)
        runBlocking {
            assertFailure(error, repository.delete(congregation, "g1"))
            assertFailure(error, repository.save(congregation, north))
        }
    }

    @Test
    fun `the android factory creates the firestore repository`() {
        mockkStatic(FirebaseFirestore::class)
        try {
            every { FirebaseFirestore.getInstance() } returns mockk(relaxed = true)
            assertIs<FirestoreServiceGroupRepository>(createServiceGroupRepository())
        } finally {
            unmockkStatic(FirebaseFirestore::class)
        }
    }

    private fun emit(snapshot: DocumentSnapshot?, error: FirebaseFirestoreException?) {
        val listener = slot<EventListener<DocumentSnapshot>>()
        every { document.addSnapshotListener(capture(listener)) } answers {
            listener.captured.onEvent(snapshot, error)
            registration
        }
    }

    private fun snapshot(name: String?): DocumentSnapshot = mockk {
        every { exists() } returns true
        every { id } returns "g1"
        every { getString("name") } returns name
    }
}
