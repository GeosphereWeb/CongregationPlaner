package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.restFields
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.testing.FakeDesktopLiveSource
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FirestoreRestTalkRepositoriesTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val slotsPath = "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.talkSchedulePath}"
    private val slot = TalkSlot(
        LocalDate(2026, 10, 25),
        LocalTime(17, 30),
        "kongress",
        "Kongress",
        true,
        confirmed = true,
        note = "Beamer",
    )

    @Test
    fun `observeYear lists the collection, keeps only that year and sorts by date`() = runWithServer(
        responder = {
            FakeResponse(
                200,
                """{"documents":[${document("2027-01-03")},${document("2026-11-01")},${document("2026-10-25")}]}""",
            )
        },
    ) { server ->
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .observeYear(congregation, 2026).first()

        assertEquals(listOf(LocalDate(2026, 10, 25), LocalDate(2026, 11, 1)), slots.map { it.date })
        assertEquals(LocalTime(17, 30), slots.first().time)
        assertEquals("Kongress", slots.first().weekEventName)
        assertTrue(slots.first().talkCancelled)
        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals(slotsPath, request.path)
        assertEquals("Bearer token-123", request.authorization)
    }

    @Test
    fun `with live listeners observeYear and observeAll read the live collection instead of REST`() = runBlocking {
        val source = FakeDesktopLiveSource(
            listOf(
                FirestoreRestDocument("2026-10-25", restFields(mapOf("time" to "17:30", "talkNumber" to 12L))),
                FirestoreRestDocument("kaputt", restFields(mapOf("time" to "17:30"))),
            ),
        )
        val live = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" }, live = source)

        val year = live.observeYear(congregation, 2026).first()
        live.observeAll(congregation).first()

        assertEquals(listOf(LocalDate(2026, 10, 25)), year.map { it.date })
        assertEquals(12, year.single().talkNumber)
        assertEquals(
            listOf(
                "collection ${congregation.talkSchedulePath} ${yearIdRange(2026)}",
                "collection ${congregation.talkSchedulePath} null",
            ),
            source.requests,
        )
    }

    @Test
    fun `observeAll keeps every year and sorts by date`() = runWithServer(
        responder = {
            FakeResponse(
                200,
                """{"documents":[${document("2027-01-03")},${document("2024-11-01")},${document("2026-10-25")}]}""",
            )
        },
    ) { server ->
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .observeAll(congregation).first()

        assertEquals(
            listOf(LocalDate(2024, 11, 1), LocalDate(2026, 10, 25), LocalDate(2027, 1, 3)),
            slots.map { it.date },
        )
        assertEquals(slotsPath, server.requests.single().path)
    }

    @Test
    fun `observeAll with a first day leaves out older slots over REST and limits the live query`() = runWithServer(
        responder = {
            FakeResponse(200, """{"documents":[${document("2024-11-01")},${document("2026-10-25")}]}""")
        },
    ) { _ ->
        val from = LocalDate(2026, 10, 25)
        val source = FakeDesktopLiveSource()

        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .observeAll(congregation, from).first()
        FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" }, live = source)
            .observeAll(congregation, from).first()

        assertEquals(listOf(from), slots.map { it.date })
        assertEquals(
            listOf("collection ${congregation.talkSchedulePath} 2026-10-25..9999-12-31"),
            source.requests,
        )
    }

    @Test
    fun `loadAll reads every year over REST even with live listeners`() = runWithServer(
        responder = {
            FakeResponse(
                200,
                """{"documents":[${document("2027-01-03")},${document("2026-02-31")},${document("2024-11-01")}]}""",
            )
        },
    ) { server ->
        val source = FakeDesktopLiveSource()
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" }, live = source)
            .loadAll(congregation)

        assertEquals(listOf(LocalDate(2024, 11, 1), LocalDate(2027, 1, 3)), slots.map { it.date })
        assertEquals(slotsPath, server.requests.single().path)
        assertTrue(source.requests.isEmpty())
    }

    @Test
    fun `observeWeekEventSlots runs a query for slots with a week event and sorts by date`() = runWithServer(
        responder = {
            FakeResponse(
                200,
                """[{"document":${document("2027-01-03")}},{"document":${document("2026-10-25")}},{"readTime":"x"}]""",
            )
        },
    ) { server ->
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .observeWeekEventSlots(congregation).first()

        assertEquals(listOf(LocalDate(2026, 10, 25), LocalDate(2027, 1, 3)), slots.map { it.date })
        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.documentPath}:runQuery", request.path)
        val query = request.body
        assertTrue(query.contains(""""collectionId":"talkSchedule""""))
        assertTrue(query.contains(""""unaryFilter":{"field":{"fieldPath":"weekEventId"},"op":"IS_NOT_NULL"}"""))
    }

    @Test
    fun `loadAssignmentsOf fails on an unreadable slot instead of dropping it`() = runWithServer(
        responder = { FakeResponse(200, """[{"document":${document("kaputt")}}]""") },
    ) { _ ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        assertFails { repository.loadAssignmentsOf(congregation, "m1") }
    }

    @Test
    fun `loadAssignmentsOf queries speaker and chairman and returns each slot once`() = runWithServer(
        responder = { request ->
            val dates = if (request.body.contains("speakerMemberId")) {
                listOf("2026-10-25")
            } else {
                listOf("2026-10-25", "2026-01-04")
            }
            FakeResponse(200, dates.joinToString(",", "[", "]") { """{"document":${document(it)}}""" })
        },
    ) { server ->
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .loadAssignmentsOf(congregation, "m1")

        assertEquals(listOf(LocalDate(2026, 1, 4), LocalDate(2026, 10, 25)), slots.map { it.date })
        assertEquals(2, server.requests.size)
    }

    @Test
    fun `observeYear follows the page token to read every page`() = runWithServer(
        responder = { request ->
            if (request.query.orEmpty().contains("pageToken=next%2F1")) {
                FakeResponse(200, """{"documents":[${document("2026-11-01")}]}""")
            } else {
                FakeResponse(200, """{"documents":[${document("2026-10-25")}],"nextPageToken":"next/1"}""")
            }
        },
    ) { server ->
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .observeYear(congregation, 2026).first()

        assertEquals(listOf(LocalDate(2026, 10, 25), LocalDate(2026, 11, 1)), slots.map { it.date })
        assertEquals(2, server.requests.size)
        assertTrue(server.requests.all { it.query.orEmpty().contains("pageSize=300") })
    }

    @Test
    fun `observeYear skips documents with an invalid id or time`() = runWithServer(
        responder = {
            FakeResponse(
                200,
                """{"documents":[${document("2026-02-31")},${document("2026-10-25")},
                    {"name":"x/talkSchedule/2026-11-01","fields":{"talkCancelled":{"booleanValue":false}}}]}""",
            )
        },
    ) {
        val slots = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .observeYear(congregation, 2026).first()

        assertEquals(listOf(LocalDate(2026, 10, 25)), slots.map { it.date })
    }

    @Test
    fun `saveSlot replaces the document with the date as id`() = runWithServer({ FakeResponse(200, "{}") }) { server ->
        val result = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .saveSlot(congregation, slot)

        assertEquals(slot, result.getOrThrow())
        val request = server.requests.single()
        assertEquals("PATCH", request.method)
        assertEquals("$slotsPath/2026-10-25", request.path)
        assertTrue(request.body.contains(""""time":{"stringValue":"17:30"}"""))
        assertTrue(request.body.contains(""""talkCancelled":{"booleanValue":true}"""))
        assertTrue(request.body.contains(""""confirmed":{"booleanValue":true}"""))
        assertTrue(request.body.contains(""""note":{"stringValue":"Beamer"}"""))
        assertTrue(request.body.contains(""""weekEventId":{"stringValue":"kongress"}"""))
    }

    @Test
    fun `saveSlots writes all slots in one commit`() = runWithServer({ FakeResponse(200, "{}") }) { server ->
        val other = TalkSlot(LocalDate(2026, 11, 1), LocalTime(10, 0), talkNumber = 12, talkTitle = "Zwölf")

        val result = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .saveSlots(congregation, listOf(slot, other))

        assertTrue(result.isSuccess)
        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}:commit", request.path)
        assertTrue(request.body.contains("${congregation.talkSchedulePath}/2026-10-25"))
        assertTrue(request.body.contains("${congregation.talkSchedulePath}/2026-11-01"))
        assertTrue(request.body.contains(""""talkNumber":{"integerValue":"12"}"""))
    }

    @Test
    fun `createMissingSlots creates only slots that do not exist yet`() = runWithServer(
        responder = { request ->
            // Firestore rejects the creation with 409 if the slot already exists.
            if (request.path.endsWith("2026-10-25")) FakeResponse(409, "{}") else FakeResponse(200, "{}")
        },
    ) { server ->
        val free = TalkSlot(LocalDate(2026, 11, 1), LocalTime(17, 30))

        val created = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .createMissingSlots(congregation, listOf(slot, free))

        assertEquals(1, created.getOrThrow())
        assertEquals(listOf("$slotsPath/2026-10-25", "$slotsPath/2026-11-01"), server.requests.map { it.path })
        assertTrue(server.requests.all { it.method == "PATCH" && it.query == "currentDocument.exists=false" })
        assertTrue(server.requests.last().body.contains(""""time":{"stringValue":"17:30"}"""))
    }

    @Test
    fun `createMissingSlots fails on an error other than an existing slot`() = runWithServer(
        responder = { FakeResponse(500, "{}") },
    ) { server ->
        val result = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .createMissingSlots(congregation, listOf(slot, TalkSlot(LocalDate(2026, 11, 1), LocalTime(17, 30))))

        assertTrue(result.isFailure)
        assertEquals(1, server.requests.size)
    }

    @Test
    fun `slot speaker is read back and written as snapshot`() = runWithServer(
        responder = { request ->
            if (request.method == "GET") {
                FakeResponse(
                    200,
                    """{"documents":[{"name":"x/talkSchedule/2026-10-25","fields":{
                        "time":{"stringValue":"17:30"},"talkCancelled":{"booleanValue":false},
                        "speakerMemberId":{"stringValue":"m1"},"speakerLastName":{"stringValue":"Muster"},
                        "speakerFirstName":{"stringValue":"Max"},
                        "chairmanMemberId":{"stringValue":"c1"},"chairmanLastName":{"stringValue":"Alt"},
                        "chairmanFirstName":{"stringValue":"Anton"}}}]}""",
                )
            } else {
                FakeResponse(200, "{}")
            }
        },
    ) { server ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        val read = repository.observeYear(congregation, 2026).first().single()
        assertEquals(Speaker("m1", "Muster", "Max"), read.speaker)
        assertEquals(Speaker("c1", "Alt", "Anton"), read.chairman)

        repository.saveSlot(congregation, read)
        val body = server.requests.last().body
        assertTrue(body.contains(""""speakerMemberId":{"stringValue":"m1"}"""))
        assertTrue(body.contains(""""speakerLastName":{"stringValue":"Muster"}"""))
        assertTrue(body.contains(""""speakerFirstName":{"stringValue":"Max"}"""))
        assertTrue(body.contains(""""chairmanMemberId":{"stringValue":"c1"}"""))
        assertTrue(body.contains(""""chairmanLastName":{"stringValue":"Alt"}"""))
        assertTrue(body.contains(""""chairmanFirstName":{"stringValue":"Anton"}"""))

        repository.saveSlot(
            congregation,
            read.copy(
                speakerMemberId = null,
                speakerLastName = null,
                speakerFirstName = null,
                chairmanMemberId = null,
                chairmanLastName = null,
                chairmanFirstName = null,
            ),
        )
        val cleared = server.requests.last().body
        assertTrue(cleared.contains(""""speakerMemberId":{"nullValue":null}"""))
        assertTrue(cleared.contains(""""chairmanMemberId":{"nullValue":null}"""))
    }

    @Test
    fun `slot talk is written as integer and title and read back`() = runWithServer(
        responder = { request ->
            if (request.method == "GET") {
                FakeResponse(
                    200,
                    """{"documents":[{"name":"x/talkSchedule/2026-10-25","fields":{
                        "time":{"stringValue":"17:30"},"talkCancelled":{"booleanValue":false},
                        "talkNumber":{"integerValue":"12"},"talkTitle":{"stringValue":"Der Weg zum Glück"}}}]}""",
                )
            } else {
                FakeResponse(200, "{}")
            }
        },
    ) { server ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        val read = repository.observeYear(congregation, 2026).first().single()
        assertEquals(12, read.talkNumber)
        assertEquals("Der Weg zum Glück", read.talkTitle)

        repository.saveSlot(congregation, read)
        val body = server.requests.last().body
        assertTrue(body.contains(""""talkNumber":{"integerValue":"12"}"""))
        assertTrue(body.contains(""""talkTitle":{"stringValue":"Der Weg zum Glück"}"""))

        repository.saveSlot(congregation, read.copy(talkNumber = null, talkTitle = null))
        assertTrue(server.requests.last().body.contains(""""talkNumber":{"nullValue":null}"""))
    }

    @Test
    fun `talk catalog reads number from the id and skips documents without a valid number`() = runWithServer({
        FakeResponse(
            200,
            """{"documents":[
                {"name":"x/talkCatalog/12","fields":{"versions":{"arrayValue":{"values":[
                    {"mapValue":{"fields":{"title":{"stringValue":"Der Weg zum Glück"},
                        "validTo":{"stringValue":"2026-12-31"}}}},
                    {"mapValue":{"fields":{"validFrom":{"stringValue":"2027-01-01"},
                        "title":{"stringValue":"Neuer Titel"}}}},
                    {"mapValue":{"fields":{"validFrom":{"stringValue":"2027-01-01"}}}}]}}}},
                {"name":"x/talkCatalog/7","fields":{"versions":{"arrayValue":{"values":[]}}}},
                {"name":"x/talkCatalog/abc","fields":{"title":{"stringValue":"Ungültig"}}},
                {"name":"x/talkCatalog/0","fields":{"title":{"stringValue":"Null"}}}]}""",
        )
    }) { server ->
        val talks = FirestoreRestTalkCatalogRepository(idTokenProvider = {
            "token-123"
        }).observeTalks(congregation.country).first()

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
        assertEquals(
            "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.country.documentPath}/talkCatalog",
            server.requests.first().path,
        )
    }

    @Test
    fun `talk catalog reads the country pause and ignores a broken one`() = runWithServer({
        val title = """{"arrayValue":{"values":[{"mapValue":{"fields":{"title":{"stringValue":"A"}}}}]}}"""
        FakeResponse(
            200,
            """{"documents":[
                {"name":"x/talkCatalog/12","fields":{"versions":$title,"pause":{"mapValue":{"fields":{
                    "from":{"stringValue":"2027-03-01"},"to":{"stringValue":"2027-05-31"}}}}}},
                {"name":"x/talkCatalog/13","fields":{"versions":$title,"pause":{"mapValue":{}}}},
                {"name":"x/talkCatalog/14","fields":{"versions":$title,"pause":{"mapValue":{"fields":{
                    "from":{"stringValue":"2027-05-31"},"to":{"stringValue":"2027-03-01"}}}}}}]}""",
        )
    }) {
        val talks = FirestoreRestTalkCatalogRepository(idTokenProvider = { "t" })
            .observeTalks(congregation.country).first()

        assertEquals(
            listOf(TalkPause(LocalDate(2027, 3, 1), LocalDate(2027, 5, 31)), TalkPause(), null),
            talks.map { it.pause },
        )
    }

    @Test
    fun `external speaker slot fields are read back and written`() = runWithServer(
        responder = { request ->
            if (request.method == "GET") {
                FakeResponse(
                    200,
                    """{"documents":[{"name":"x/talkSchedule/2026-10-25","fields":{
                        "time":{"stringValue":"17:30"},"talkCancelled":{"booleanValue":false},
                        "externalSpeakerId":{"stringValue":"e1"},"speakerLastName":{"stringValue":"Extern"},
                        "speakerFirstName":{"stringValue":"Eva"},"speakerCongregation":{"stringValue":"Nord"}}}]}""",
                )
            } else {
                FakeResponse(200, "{}")
            }
        },
    ) { server ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        val read = repository.observeYear(congregation, 2026).first().single()
        assertEquals(ExternalSpeaker("e1", "Extern", "Eva", "Nord"), read.externalSpeaker)

        repository.saveSlot(congregation, read)
        val body = server.requests.last().body
        assertTrue(body.contains(""""externalSpeakerId":{"stringValue":"e1"}"""))
        assertTrue(body.contains(""""speakerCongregation":{"stringValue":"Nord"}"""))
    }

    @Test
    fun `saveSlot writes null for a missing week event`() = runWithServer({ FakeResponse(200, "{}") }) { server ->
        FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })
            .saveSlot(congregation, slot.copy(weekEventId = null, weekEventName = null, talkCancelled = false))

        assertTrue(server.requests.single().body.contains(""""weekEventId":{"nullValue":null}"""))
    }

    @Test
    fun `deleteSlot deletes the document of the day and reports failures`() = runWithServer({ request ->
        if (request.path.endsWith("2026-10-25")) FakeResponse(200, "{}") else FakeResponse(403)
    }) { server ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        assertTrue(repository.deleteSlot(congregation, LocalDate(2026, 10, 25)).isSuccess)
        assertEquals("DELETE", server.requests.single().method)
        assertTrue(repository.deleteSlot(congregation, LocalDate(2026, 11, 1)).isFailure)
    }

    @Test
    fun `week events are read from the collection of the country`() = runWithServer({
        FakeResponse(
            200,
            """{"documents":[{"name":"x/weekEvents/kongress","fields":{
                "name":{"stringValue":"Kongress"},"cancelsTalk":{"booleanValue":true}}},
                {"name":"x/weekEvents/besuch","fields":{"name":{"stringValue":"Kreisaufseher"}}}]}""",
        )
    }) { server ->
        val events = FirestoreRestWeekEventRepository(idTokenProvider = { "token-123" })
            .observeWeekEvents(congregation.country).first()

        assertEquals(listOf(WeekEvent("kongress", "Kongress", true), WeekEvent("besuch", "Kreisaufseher")), events)
        assertEquals(
            "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.country.documentPath}/weekEvents",
            server.requests.single().path,
        )
    }

    private fun document(id: String) = """{"name":"x/talkSchedule/$id","fields":{
        "time":{"stringValue":"17:30"},
        "talkCancelled":{"booleanValue":true},
        "confirmed":{"booleanValue":true},
        "note":{"stringValue":"Beamer"},
        "weekEventId":{"stringValue":"kongress"},
        "weekEventName":{"stringValue":"Kongress"}}}"""

    private fun runWithServer(
        responder: (FakeFirestoreRestServer.RecordedRequest) -> FakeResponse,
        block: suspend (FakeFirestoreRestServer) -> Unit,
    ) {
        FakeFirestoreRestServer(responder).use { server ->
            withFirestoreRestConfig(server) { runBlocking { block(server) } }
        }
    }

    @Test
    fun `setConfirmed patches only the confirmed field of an existing slot`() = runWithServer({
        FakeResponse(200, "{}")
    }) { server ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        assertTrue(repository.setConfirmed(congregation, LocalDate(2026, 10, 25), true).isSuccess)

        val request = server.requests.single()
        assertEquals("PATCH", request.method)
        assertTrue(request.path.endsWith("/2026-10-25"))
        assertEquals("updateMask.fieldPaths=confirmed&currentDocument.exists=true", request.query)
        assertTrue(request.body.contains(""""confirmed":{"booleanValue":true}"""))
        assertFalse(request.body.contains("time"))
    }

    @Test
    fun `setConfirmed reports a rejected write`() = runWithServer({ FakeResponse(403) }) { _ ->
        val repository = FirestoreRestTalkScheduleRepository(idTokenProvider = { "token-123" })

        assertTrue(repository.setConfirmed(congregation, LocalDate(2026, 10, 25), true).isFailure)
    }
}
