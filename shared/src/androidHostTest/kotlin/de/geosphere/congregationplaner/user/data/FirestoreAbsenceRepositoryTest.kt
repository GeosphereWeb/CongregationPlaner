package de.geosphere.congregationplaner.user.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.testing.successTask
import de.geosphere.congregationplaner.user.domain.model.Absence
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FirestoreAbsenceRepositoryTest {
    private val firestore = mockk<FirebaseFirestore>()
    private val collection = mockk<CollectionReference>()
    private val document = mockk<DocumentReference> { every { id } returns "a1" }
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val repository = FirestoreAbsenceRepository(firestore)
    private val absence = Absence("a1", "m1", LocalDate(2027, 1, 3), LocalDate(2027, 1, 5))

    init {
        every { firestore.collection(congregation.absencesPath) } returns collection
    }

    @Test
    fun `loading reads the absences of the member from the server`() = runBlocking {
        val query = mockk<Query>()
        val snapshot = mockk<QuerySnapshot> { every { documents } returns listOf(snapshot()) }
        every { collection.whereEqualTo("memberId", "m1") } returns query
        every { query.get(Source.SERVER) } returns successTask(snapshot)

        assertEquals(listOf(absence), repository.loadOf(congregation, "m1"))
    }

    @Test
    fun `add writes the three fields and delete removes the document`() = runBlocking {
        val fields = slot<Any>()
        every { collection.document() } returns document
        every { collection.document("a1") } returns document
        every { document.set(capture(fields)) } returns successTask<Void?>(null)
        every { document.delete() } returns successTask<Void?>(null)

        assertEquals(absence, repository.add(congregation, absence.copy(id = "")).getOrThrow())
        assertEquals(mapOf("memberId" to "m1", "from" to "2027-01-03", "to" to "2027-01-05"), fields.captured)
        repository.delete(congregation, "a1").getOrThrow()
        verify { document.delete() }
    }

    private fun snapshot(): DocumentSnapshot = mockk {
        every { id } returns "a1"
        every { getString("memberId") } returns "m1"
        every { getString("from") } returns "2027-01-03"
        every { getString("to") } returns "2027-01-05"
    }
}
