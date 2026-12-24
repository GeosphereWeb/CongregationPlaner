package de.geosphere.congregationplaner.release.data

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class FirestoreReleaseRequirementRepositoryTest {
    private val document = mockk<DocumentReference>()
    private val firestore = mockk<FirebaseFirestore> {
        every { collection("appConfig").document("release") } returns document
    }
    private val registration = mockk<ListenerRegistration>(relaxed = true)
    private val repository = FirestoreReleaseRequirementRepository(firestore)
    private val requirement = ReleaseRequirement("0.7.0", "https://1drv.ms/f/x")

    @Test
    fun `the requirement is read and the listener removed`() = runBlocking {
        emit(snapshot())

        assertEquals(requirement, repository.observe().first())
        verify { registration.remove() }
    }

    @Test
    fun `an incomplete document means no requirement`() = runBlocking {
        emit(snapshot(downloadUrl = null))

        assertNull(repository.observe().first())
    }

    @Test
    fun `a version stored as a number means no requirement`() = runBlocking {
        // The Firebase console bypasses the rules; an exception in the listener would crash the app at every start.
        emit(snapshot(minVersion = 0.7))

        assertNull(repository.observe().first())
    }

    @Test
    fun `a document missing only in the local cache is not reported`() = runBlocking {
        // Offline the SDK claims that an unknown document does not exist; that must not lift a remembered block.
        emit(snapshot(exists = false, fromCache = true), snapshot())

        assertEquals(requirement, repository.observe().first())
    }

    @Test
    fun `a document missing on the server means no requirement`() = runBlocking {
        emit(snapshot(exists = false, minVersion = null, downloadUrl = null))

        assertNull(repository.observe().first())
    }

    @Test
    fun `a listener error is reported`(): Unit = withMockedLog {
        val listener = slot<EventListener<DocumentSnapshot>>()
        every { document.addSnapshotListener(MetadataChanges.INCLUDE, capture(listener)) } answers {
            listener.captured.onEvent(null, mockk<FirebaseFirestoreException>(relaxed = true))
            registration
        }

        runBlocking { assertFailsWith<FirebaseFirestoreException> { repository.observe().first() } }
    }

    @Test
    fun `save writes both fields and failures are reported`(): Unit = withMockedLog {
        val fields = slot<Any>()
        every { document.set(capture(fields)) } returns successTask<Void?>(null)
        runBlocking { assertEquals(Unit, repository.save(requirement).getOrThrow()) }
        assertEquals(mapOf("minVersion" to "0.7.0", "downloadUrl" to "https://1drv.ms/f/x"), fields.captured)

        val error = IllegalStateException("permission denied")
        every { document.set(any()) } returns failedTask<Void?>(error)
        runBlocking { assertFailure(error, repository.save(requirement)) }
    }

    @Test
    fun `the android factory creates the firestore repository`() {
        mockkStatic(FirebaseFirestore::class)
        try {
            every { FirebaseFirestore.getInstance() } returns mockk(relaxed = true)
            assertIs<FirestoreReleaseRequirementRepository>(createReleaseRequirementRepository())
        } finally {
            unmockkStatic(FirebaseFirestore::class)
        }
    }

    private fun emit(vararg snapshots: DocumentSnapshot) {
        val listener = slot<EventListener<DocumentSnapshot>>()
        every { document.addSnapshotListener(MetadataChanges.INCLUDE, capture(listener)) } answers {
            snapshots.forEach { listener.captured.onEvent(it, null) }
            registration
        }
    }

    private fun snapshot(
        exists: Boolean = true,
        fromCache: Boolean = false,
        minVersion: Any? = "0.7.0",
        downloadUrl: Any? = "https://1drv.ms/f/x",
    ): DocumentSnapshot {
        val snapshot = mockk<DocumentSnapshot>()
        every { snapshot.exists() } returns exists
        every { snapshot.metadata } returns mockk { every { isFromCache } returns fromCache }
        every { snapshot.get("minVersion") } returns minVersion
        every { snapshot.get("downloadUrl") } returns downloadUrl
        // Like the SDK: getString throws for any other type than text.
        every { snapshot.getString("minVersion") } answers { minVersion as String? }
        every { snapshot.getString("downloadUrl") } answers { downloadUrl as String? }
        return snapshot
    }
}
