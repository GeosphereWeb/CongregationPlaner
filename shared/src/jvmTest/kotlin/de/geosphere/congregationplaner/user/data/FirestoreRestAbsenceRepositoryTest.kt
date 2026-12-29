package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.RecordedRequest
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import de.geosphere.congregationplaner.user.domain.model.Absence
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FirestoreRestAbsenceRepositoryTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val path = "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.absencesPath}"
    private val repository = FirestoreRestAbsenceRepository(idTokenProvider = { "token-123" })
    private val absence = Absence("a1", "m1", LocalDate(2027, 1, 3), LocalDate(2027, 1, 5))
    private val document = """{"name":"x/absences/a1","fields":{"memberId":{"stringValue":"m1"},""" +
        """"from":{"stringValue":"2027-01-03"},"to":{"stringValue":"2027-01-05"}}}"""

    @Test
    fun `observe all maps the absences and skips broken documents`() = runWithServer({
        FakeResponse(200, """{"documents":[$document,{"name":"x/absences/a2","fields":{}}]}""")
    }) { server ->
        assertEquals(listOf(absence), repository.observeAll(congregation).first())
        assertEquals(path, server.requests.single().path)
    }

    @Test
    fun `the absences of one member are queried by member id`() = runWithServer({
        FakeResponse(200, """[{"document":$document},{"readTime":"x"}]""")
    }) { server ->
        assertEquals(listOf(absence), repository.loadOf(congregation, "m1"))
        assertEquals(listOf(absence), repository.observeOf(congregation, "m1").first())
        val request = server.requests.first()
        assertTrue(request.path.endsWith(":runQuery"))
        assertTrue(request.body.contains(""""stringValue":"m1""""))
    }

    @Test
    fun `add posts a new document and delete removes it`() = runWithServer({ request ->
        FakeResponse(200, if (request.method == "POST") """{"name":"x/absences/new1","fields":{}}""" else "{}")
    }) { server ->
        assertEquals(absence.copy(id = "new1"), repository.add(congregation, absence.copy(id = "")).getOrThrow())
        val post = server.requests.last()
        assertEquals(path, post.path)
        assertTrue(post.body.contains(""""from":{"stringValue":"2027-01-03"}"""))

        assertTrue(repository.delete(congregation, "a1").isSuccess)
        assertEquals("$path/a1", server.requests.last().path)
    }

    @Test
    fun `the desktop factory creates the rest repository`() {
        assertIs<FirestoreRestAbsenceRepository>(createAbsenceRepository())
    }

    private fun runWithServer(
        responder: (RecordedRequest) -> FakeResponse,
        block: suspend (FakeFirestoreRestServer) -> Unit,
    ) {
        FakeFirestoreRestServer(responder).use { server ->
            withFirestoreRestConfig(server) { runBlocking { block(server) } }
        }
    }
}
