package de.geosphere.congregationplaner.talk.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreHttpException
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.booleanField
import de.geosphere.congregationplaner.firestore.cachedQuery
import de.geosphere.congregationplaner.firestore.firestoreBoolean
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreNullableInteger
import de.geosphere.congregationplaner.firestore.firestoreNullableString
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.listAllDocuments
import de.geosphere.congregationplaner.firestore.observe
import de.geosphere.congregationplaner.firestore.optionalIntField
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.parseDocument
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.net.http.HttpClient

internal class FirestoreRestTalkScheduleRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : TalkScheduleRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing the talk schedule.")

    // shortcut: die REST-Liste kennt hier keinen ID-Bereich, deshalb wird die ganze Collection seitenweise geladen
    // und nach Jahr gefiltert; bei sehr vielen Terminen (Jahrzehnte) auf eine StructuredQuery umstellen.
    // Ein Dokument mit ungültiger ID oder Zeit wird übersprungen, damit es nicht das ganze Jahr blockiert.
    override fun observeYear(congregation: CongregationRef, year: Int): Flow<List<TalkSlot>> {
        val range = yearIdRange(year)
        val source = live?.collection(congregation.talkSchedulePath, range) ?: scheduleDocuments(congregation)
        return source.map { documents ->
            documents.filter { it.id in range }.mapNotNull { runCatching { it.toSlot() }.getOrNull() }
        }
    }

    override fun observeAll(congregation: CongregationRef, from: LocalDate?): Flow<List<TalkSlot>> {
        val range = from?.let { it.toString()..LAST_SLOT_ID }
        val source = live?.collection(congregation.talkSchedulePath, range) ?: scheduleDocuments(congregation)
        return source.map { documents ->
            documents.filter { range == null || it.id in range }.mapNotNull { runCatching { it.toSlot() }.getOrNull() }
        }
    }

    // Always REST: the first value of a live listener may hold only the slots other listeners already keep in memory.
    override suspend fun loadAll(congregation: CongregationRef): List<TalkSlot> = withContext(Dispatchers.IO) {
        client.listAllDocuments(congregation.talkSchedulePath)
            .mapNotNull { runCatching { it.toSlot() }.getOrNull() }
            .sortedBy { it.date }
    }

    // Jahr und Gesamtbestand lesen dieselbe Collection; der Zwischenspeicher liest sie nur einmal (CP-214).
    private fun scheduleDocuments(congregation: CongregationRef): Flow<List<FirestoreRestDocument>> =
        cachedQuery("talkSchedule:$congregation") {
            client.listAllDocuments(congregation.talkSchedulePath).sortedBy { it.id }
        }

    // Only this filter matches the rule that lets members without a planner role read the slots (ADR-0037).
    override fun observeWeekEventSlots(congregation: CongregationRef): Flow<List<TalkSlot>> = live.observe(
        "talkSchedule:$congregation:weekEvents",
        { notNull(congregation.talkSchedulePath, WEEK_EVENT_ID_FIELD) },
        {
            val url = "${client.collectionUrl(congregation.documentPath)}:runQuery"
            // Each result row holds a document, except the row that only reports the read time.
            JsonParser.parseString(client.request("POST", url, WEEK_EVENT_SLOTS_QUERY))
                .asJsonArray
                .mapNotNull { row -> row.asJsonObject.getAsJsonObject("document") }
                .map { parseDocument(it) }
        },
    ) { documents ->
        // Ein Filter auf ein Feld ordnet nach diesem Feld; der Tag steckt in der ID.
        documents.sortedBy { it.id }.mapNotNull { document -> runCatching { document.toSlot() }.getOrNull() }
    }

    override suspend fun saveSlot(congregation: CongregationRef, slot: TalkSlot): Result<TalkSlot> = runCatchingIo {
        // PATCH ohne updateMask ersetzt das Dokument und legt es bei Bedarf an.
        client.request("PATCH", client.documentUrl(congregation.talkSchedulePath, slot.id), slot.toBody())
        slot
    }

    override suspend fun saveSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Unit> = runCatchingIo {
        client.commit(slots.map { client.writeUpdate("${congregation.talkSchedulePath}/${it.id}", it.toFields()) })
    }

    // `currentDocument.exists=false` lässt Firestore einen vorhandenen Termin mit 409 ablehnen, statt ihn zu ersetzen.
    override suspend fun createMissingSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Int> =
        runCatchingIo {
            slots.count { slot ->
                val url = "${client.documentUrl(congregation.talkSchedulePath, slot.id)}?currentDocument.exists=false"
                try {
                    client.request("PATCH", url, slot.toBody())
                    true
                } catch (exception: FirestoreHttpException) {
                    if (exception.status != HTTP_CONFLICT) throw exception
                    false
                }
            }
        }

    override suspend fun deleteSlot(congregation: CongregationRef, date: LocalDate): Result<Unit> =
        runCatchingIo { client.request("DELETE", client.documentUrl(congregation.talkSchedulePath, date.toString())) }
            .map {}

    // updateMask begrenzt den PATCH auf dieses Feld, currentDocument.exists verhindert, dass ein fehlender Termin
    // entsteht; die Rules erlauben dem Helfer genau das.
    override suspend fun setConfirmed(
        congregation: CongregationRef,
        date: LocalDate,
        confirmed: Boolean,
    ): Result<Unit> = runCatchingIo {
        client.request(
            method = "PATCH",
            url = "${client.documentUrl(congregation.talkSchedulePath, date.toString())}?" +
                "${client.updateMask(listOf("confirmed"))}&currentDocument.exists=true",
            body = firestoreFields(JsonObject().apply { add("confirmed", firestoreBoolean(confirmed)) }),
        )
    }
}

private fun FirestoreRestDocument.toSlot(): TalkSlot = TalkSlot(
    date = LocalDate.parse(id),
    time = LocalTime.parse(fields.optionalStringField("time").orEmpty()),
    weekEventId = fields.optionalStringField(WEEK_EVENT_ID_FIELD),
    weekEventName = fields.optionalStringField("weekEventName"),
    talkCancelled = fields.booleanField("talkCancelled"),
    confirmed = fields.booleanField("confirmed"),
    talkNumber = fields.optionalIntField("talkNumber"),
    talkTitle = fields.optionalStringField("talkTitle"),
    speakerMemberId = fields.optionalStringField("speakerMemberId"),
    speakerLastName = fields.optionalStringField("speakerLastName"),
    speakerFirstName = fields.optionalStringField("speakerFirstName"),
    chairmanMemberId = fields.optionalStringField("chairmanMemberId"),
    chairmanLastName = fields.optionalStringField("chairmanLastName"),
    chairmanFirstName = fields.optionalStringField("chairmanFirstName"),
    externalSpeakerId = fields.optionalStringField("externalSpeakerId"),
    speakerCongregation = fields.optionalStringField("speakerCongregation"),
    note = fields.optionalStringField("note"),
    requestId = fields.optionalStringField("requestId"),
)

private const val HTTP_CONFLICT = 409

/** Upper end of an open ID range; the IDs are ISO dates. */
private const val LAST_SLOT_ID = "9999-12-31"

/** Strukturierte Abfrage: die Termine der Versammlung, deren Wochenereignis gesetzt ist. */
private val WEEK_EVENT_SLOTS_QUERY: String = JsonObject().apply {
    val filter = JsonObject().apply {
        add("field", JsonObject().apply { addProperty("fieldPath", WEEK_EVENT_ID_FIELD) })
        addProperty("op", "IS_NOT_NULL")
    }
    val query = JsonObject().apply {
        add(
            "from",
            JsonArray().apply {
                add(JsonObject().apply { addProperty("collectionId", TALK_SCHEDULE_SUBCOLLECTION) })
            },
        )
        add("where", JsonObject().apply { add("unaryFilter", filter) })
    }
    add("structuredQuery", query)
}.toString()

private fun TalkSlot.toBody(): String = firestoreFields(toFields())

internal fun TalkSlot.toFields(): JsonObject = JsonObject().apply {
    add("time", firestoreString(time.toString()))
    add("talkCancelled", firestoreBoolean(talkCancelled))
    add("confirmed", firestoreBoolean(confirmed))
    add("note", firestoreNullableString(note))
    add(WEEK_EVENT_ID_FIELD, firestoreNullableString(weekEventId))
    add("weekEventName", firestoreNullableString(weekEventName))
    add("talkNumber", firestoreNullableInteger(talkNumber))
    add("talkTitle", firestoreNullableString(talkTitle))
    add("speakerMemberId", firestoreNullableString(speakerMemberId))
    add("speakerLastName", firestoreNullableString(speakerLastName))
    add("speakerFirstName", firestoreNullableString(speakerFirstName))
    add("chairmanMemberId", firestoreNullableString(chairmanMemberId))
    add("chairmanLastName", firestoreNullableString(chairmanLastName))
    add("chairmanFirstName", firestoreNullableString(chairmanFirstName))
    add("externalSpeakerId", firestoreNullableString(externalSpeakerId))
    add("speakerCongregation", firestoreNullableString(speakerCongregation))
    add("requestId", firestoreNullableString(requestId))
}
