package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.RecordedRequest
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestoreRestServiceGroupRepositoryTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val groupsPath = "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.serviceGroupsPath}"
    private val repository = FirestoreRestServiceGroupRepository(idTokenProvider = { "token-123" })
    private val north = ServiceGroup("g1", "Gruppe Nord")
    private val northDocument = """{"name":"x/serviceGroups/g1","fields":{"name":{"stringValue":"Gruppe Nord"}}}"""

    @Test
    fun `observe maps all groups`() = runWithServer({
        FakeResponse(200, """{"documents":[$northDocument]}""")
    }) { server ->
        assertEquals(listOf(north), repository.observeServiceGroups(congregation).first())
        assertEquals(groupsPath, server.requests.single().path)
    }

    @Test
    fun `a single group is read by its id and is null while missing`() = runWithServer({ request ->
        if (request.path.endsWith("/g1")) FakeResponse(200, northDocument) else FakeResponse(404)
    }) { server ->
        assertEquals(north, repository.observeServiceGroup(congregation, "g1").first())
        assertEquals("$groupsPath/g1", server.requests.single().path)
        assertNull(repository.observeServiceGroup(congregation, "gone").first())
    }

    @Test
    fun `save posts a new group and patches an existing one`() = runWithServer({ request ->
        FakeResponse(200, if (request.method == "POST") """{"name":"x/serviceGroups/new1","fields":{}}""" else "{}")
    }) { server ->
        assertEquals(north.copy(id = "new1"), repository.save(congregation, north.copy(id = "")).getOrThrow())
        val post = server.requests.last()
        assertEquals("POST", post.method)
        assertEquals(groupsPath, post.path)
        assertTrue(post.body.contains(""""name":{"stringValue":"Gruppe Nord"}"""))

        assertEquals(north, repository.save(congregation, north).getOrThrow())
        assertEquals("PATCH", server.requests.last().method)
        assertEquals("$groupsPath/g1", server.requests.last().path)
    }

    @Test
    fun `delete removes the document and reports failures`() = runWithServer({ request ->
        if (request.path.endsWith("/g1")) FakeResponse(200, "{}") else FakeResponse(403)
    }) { server ->
        assertTrue(repository.delete(congregation, "g1").isSuccess)
        assertEquals("DELETE", server.requests.single().method)
        assertTrue(repository.delete(congregation, "other").isFailure)
    }

    @Test
    fun `the desktop factory creates the rest repository`() {
        assertIs<FirestoreRestServiceGroupRepository>(createServiceGroupRepository())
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
