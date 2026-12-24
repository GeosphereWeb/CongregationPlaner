package de.geosphere.congregationplaner.release.data

import com.google.gson.JsonObject
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.testing.FakeDesktopLiveSource
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.RecordedRequest
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestoreRestReleaseRequirementRepositoryTest {
    private val path = "${FakeFirestoreRestServer.DOCUMENTS_PATH}/appConfig/release"
    private val requirement = ReleaseRequirement("0.7.0", "https://1drv.ms/f/x")

    // Nobody is signed in: the version is checked before the login screen.
    private val repository = FirestoreRestReleaseRequirementRepository(idTokenProvider = { null })

    @Test
    fun `the requirement is read without signing in`() = runWithServer({
        FakeResponse(
            200,
            """{"name":"x/appConfig/release","fields":{"minVersion":{"stringValue":"0.7.0"},""" +
                """"downloadUrl":{"stringValue":"https://1drv.ms/f/x"}}}""",
        )
    }) { server ->
        assertEquals(requirement, repository.observe().first())
        assertEquals(path, server.requests.single().path)
    }

    @Test
    fun `a missing document means no requirement`() = runWithServer({ FakeResponse(404) }) {
        assertNull(repository.observe().first())
    }

    @Test
    fun `an incomplete document means no requirement`() = runWithServer({
        FakeResponse(200, """{"name":"x/appConfig/release","fields":{"minVersion":{"stringValue":"0.7.0"}}}""")
    }) {
        assertNull(repository.observe().first())
    }

    @Test
    fun `the live source is asked for a confirmed document`() = runBlocking {
        val fields = JsonObject().apply {
            add("minVersion", firestoreString("0.7.0"))
            add("downloadUrl", firestoreString("https://1drv.ms/f/x"))
        }
        val live = FakeDesktopLiveSource(listOf(FirestoreRestDocument("release", fields)))

        assertEquals(requirement, FirestoreRestReleaseRequirementRepository(live = live).observe().first())
        assertEquals(listOf("confirmedDocument appConfig release"), live.requests)
    }

    @Test
    fun `save replaces the document and reports failures`() {
        runWithServer({ FakeResponse(200, "{}") }) { server ->
            assertTrue(repository.save(requirement).isSuccess)
            val request = server.requests.single()
            assertEquals("PATCH", request.method)
            assertEquals(path, request.path)
            assertTrue(request.body.contains(""""minVersion":{"stringValue":"0.7.0"}"""))
            assertTrue(request.body.contains(""""downloadUrl":{"stringValue":"https://1drv.ms/f/x"}"""))
        }
        runWithServer({ FakeResponse(403) }) { assertTrue(repository.save(requirement).isFailure) }
    }

    @Test
    fun `the desktop factory creates the rest repository`() {
        assertIs<FirestoreRestReleaseRequirementRepository>(createReleaseRequirementRepository())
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
