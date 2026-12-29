package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FirestoreRestSpeakerRequestRepositoryTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")

    @Test
    fun `observeRequests maps requests with contact attempts and skips invalid documents`() = runWithServer({
        FakeResponse(
            200,
            """{"documents":[
                {"name":"x/talkRequests/bad","fields":{"createdOn":{"stringValue":"2026-02-31"}}},
                {"name":"x/talkRequests/r1","fields":{
                    "createdOn":{"stringValue":"2026-11-10"},
                    "note":{"stringValue":"Frühjahr"},
                    "speakerLastName":{"stringValue":"Huber"},
                    "talkNumber":{"integerValue":"12"},
                    "remindOn":{"stringValue":"2026-11-27"},
                    "deferredOn":{"stringValue":"2026-11-25"},
                    "contactAttempts":{"arrayValue":{"values":[
                        {"mapValue":{"fields":{"date":{"stringValue":"2026-11-12"},
                            "kind":{"stringValue":"CALL"},"result":{"stringValue":"REACHED"},
                            "note":{"stringValue":"zurückrufen"}}}},
                        {"mapValue":{"fields":{"date":{"stringValue":"2026-11-20"},"kind":{"stringValue":"CALL"},
                            "result":{"stringValue":"NOT_REACHED"},"note":{"nullValue":null}}}},
                        {"mapValue":{"fields":{"date":{"stringValue":"2026-11-21"},"kind":{"stringValue":"CALL"},
                            "note":{"nullValue":null}}}},
                        {"mapValue":{"fields":{"date":{"stringValue":"2026-11-22"},"kind":{"stringValue":"VOICEMAIL"},
                            "result":{"stringValue":"NOT_REACHED"},"note":{"nullValue":null}}}}
                    ]}}}}
            ]}""",
        )
    }) { server ->
        val read = FirestoreRestSpeakerRequestRepository(idTokenProvider = { "token-123" })
            .observeRequests(congregation).first()

        assertEquals(
            listOf(
                SpeakerRequest(
                    id = "r1",
                    createdOn = LocalDate(2026, 11, 10),
                    note = "Frühjahr",
                    contactAttempts = listOf(
                        ContactAttempt(
                            LocalDate(2026, 11, 12),
                            ContactKind.CALL,
                            ContactResult.REACHED,
                            "zurückrufen",
                        ),
                        ContactAttempt(LocalDate(2026, 11, 20), ContactKind.CALL, ContactResult.NOT_REACHED),
                    ),
                    speakerLastName = "Huber",
                    talkNumber = 12,
                    remindOn = LocalDate(2026, 11, 27),
                    deferredOn = LocalDate(2026, 11, 25),
                ),
            ),
            read,
        )
        assertEquals(
            "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.talkRequestsPath}",
            server.requests.single().path,
        )
    }

    @Test
    fun `commit sends all writes and deletes in one commit`() = runWithServer({ FakeResponse(200, "{}") }) { server ->
        val result = FirestoreRestSpeakerRequestRepository(idTokenProvider = { "token-123" }).commit(
            congregation,
            ScheduleWrite(
                saveSlots = listOf(TalkSlot(LocalDate(2026, 12, 6), LocalTime(10, 0), requestId = "r1")),
                deleteSlotDates = listOf(LocalDate(2026, 11, 29)),
                saveRequests = listOf(
                    SpeakerRequest(
                        "r1",
                        LocalDate(2026, 11, 10),
                        contactAttempts = listOf(
                            ContactAttempt(LocalDate(2026, 11, 12), ContactKind.EMAIL, ContactResult.MESSAGE_SENT),
                        ),
                        remindOn = LocalDate(2026, 11, 27),
                    ),
                ),
                deleteRequestIds = listOf("r0"),
            ),
        )

        assertTrue(result.isSuccess)
        val body = server.requests.single().body
        assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}:commit", server.requests.single().path)
        assertTrue(body.contains("${congregation.talkSchedulePath}/2026-12-06"))
        assertTrue(body.contains(""""requestId":{"stringValue":"r1"}"""))
        assertTrue(body.contains(""""delete":""") && body.contains("${congregation.talkSchedulePath}/2026-11-29"))
        assertTrue(body.contains("${congregation.talkRequestsPath}/r1"))
        assertTrue(body.contains("${congregation.talkRequestsPath}/r0"))
        assertTrue(body.contains(""""kind":{"stringValue":"EMAIL"}"""))
        assertTrue(body.contains(""""result":{"stringValue":"MESSAGE_SENT"}"""))
        assertTrue(body.contains(""""remindOn":{"stringValue":"2026-11-27"}"""))
        assertTrue(body.contains(""""deferredOn":{"nullValue":null}"""))
    }

    @Test
    fun `commit writes the deferral date`() = runWithServer({ FakeResponse(200, "{}") }) { server ->
        val deferred = SpeakerRequest("r1", LocalDate(2026, 11, 10), deferredOn = LocalDate(2026, 12, 28))

        FirestoreRestSpeakerRequestRepository(idTokenProvider = { "token-123" })
            .commit(congregation, ScheduleWrite(saveRequests = listOf(deferred)))

        assertTrue(server.requests.single().body.contains(""""deferredOn":{"stringValue":"2026-12-28"}"""))
    }

    private fun runWithServer(
        responder: (FakeFirestoreRestServer.RecordedRequest) -> FakeResponse,
        block: suspend (FakeFirestoreRestServer) -> Unit,
    ) {
        FakeFirestoreRestServer(responder).use { server ->
            withFirestoreRestConfig(server) { runBlocking { block(server) } }
        }
    }
}
