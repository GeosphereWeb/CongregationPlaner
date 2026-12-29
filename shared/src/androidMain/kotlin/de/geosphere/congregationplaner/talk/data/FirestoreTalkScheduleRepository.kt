package de.geosphere.congregationplaner.talk.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import de.geosphere.congregationplaner.auth.data.AndroidFirestoreProvider
import de.geosphere.congregationplaner.firestore.awaitResult
import de.geosphere.congregationplaner.firestore.logFirestoreFailure
import de.geosphere.congregationplaner.firestore.observeDocuments
import de.geosphere.congregationplaner.firestore.runFirestoreWrite
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

actual fun createTalkScheduleRepository(): TalkScheduleRepository =
    FirestoreTalkScheduleRepository(AndroidFirestoreProvider.firestore)

internal class FirestoreTalkScheduleRepository(private val firestore: FirebaseFirestore) : TalkScheduleRepository {
    override fun observeYear(congregation: CongregationRef, year: Int): Flow<List<TalkSlot>> {
        val range = yearIdRange(year)
        val query = firestore.collection(congregation.talkSchedulePath)
            .whereGreaterThanOrEqualTo(FieldPath.documentId(), range.start)
            .whereLessThanOrEqualTo(FieldPath.documentId(), range.endInclusive)
        return observeDocuments(query, "talk slot", ::toSlotOrNull).map { it.filterNotNull() }
    }

    override fun observeAll(congregation: CongregationRef, from: LocalDate?): Flow<List<TalkSlot>> {
        val all = firestore.collection(congregation.talkSchedulePath)
        val query = from?.let { all.whereGreaterThanOrEqualTo(FieldPath.documentId(), it.toString()) } ?: all
        return observeDocuments(query, "talk slot", ::toSlotOrNull)
            .map { slots -> slots.filterNotNull().sortedBy { it.date } }
    }

    override suspend fun loadAll(congregation: CongregationRef): List<TalkSlot> =
        firestore.collection(congregation.talkSchedulePath).get(Source.SERVER).awaitResult().documents
            .mapNotNull(::toSlotOrNull)
            .sortedBy { it.date }

    // Two queries because the rules allow a member only queries that filter on their own id.
    override suspend fun loadAssignmentsOf(congregation: CongregationRef, memberId: String): List<TalkSlot> =
        listOf("speakerMemberId", "chairmanMemberId")
            .flatMap { field ->
                firestore.collection(congregation.talkSchedulePath)
                    .whereEqualTo(field, memberId)
                    .get(Source.SERVER)
                    .awaitResult()
                    .documents
            }
            .distinctBy { it.id }
            // Dropping an unreadable slot would let a scheduled member record an absence.
            .map { checkNotNull(toSlotOrNull(it)) { "Unreadable talk slot ${it.id}." } }
            .sortedBy { it.date }

    // Only this filter matches the rule that lets members without a planner role read the slots (ADR-0037).
    override fun observeWeekEventSlots(congregation: CongregationRef): Flow<List<TalkSlot>> = observeDocuments(
        firestore.collection(congregation.talkSchedulePath).whereNotEqualTo(WEEK_EVENT_ID_FIELD, null),
        "talk slot",
        ::toSlotOrNull,
    ).map { slots -> slots.filterNotNull().sortedBy { it.date } }

    override suspend fun saveSlot(congregation: CongregationRef, slot: TalkSlot): Result<TalkSlot> =
        runFirestoreWrite("save talk slot") {
            firestore.collection(congregation.talkSchedulePath).document(slot.id)
                .set(slot.toFirestoreFields())
                .awaitResult()
            slot
        }

    override suspend fun saveSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Unit> =
        runFirestoreWrite("save talk slots") {
            val collection = firestore.collection(congregation.talkSchedulePath)
            val batch = firestore.batch()
            slots.forEach { batch.set(collection.document(it.id), it.toFirestoreFields()) }
            batch.commit().awaitResult()
            Unit
        }

    // The transaction first reads all days and writes only the missing ones; so a second device does not overwrite
    // anything that was created in the meantime.
    override suspend fun createMissingSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Int> =
        runFirestoreWrite("create talk slots") {
            val collection = firestore.collection(congregation.talkSchedulePath)
            firestore.runTransaction { transaction ->
                val missing = slots.filter { !transaction.get(collection.document(it.id)).exists() }
                missing.forEach { transaction.set(collection.document(it.id), it.toFirestoreFields()) }
                missing.size
            }.awaitResult()
        }

    override suspend fun deleteSlot(congregation: CongregationRef, date: LocalDate): Result<Unit> =
        runFirestoreWrite("delete talk slot") {
            firestore.collection(congregation.talkSchedulePath).document(date.toString()).delete().awaitResult()
        }

    // update() changes only this field and creates no missing slot; the rules allow the helper exactly that.
    override suspend fun setConfirmed(
        congregation: CongregationRef,
        date: LocalDate,
        confirmed: Boolean,
    ): Result<Unit> = runFirestoreWrite("confirm talk slot speaker") {
        firestore.collection(congregation.talkSchedulePath).document(date.toString())
            .update(mapOf("confirmed" to confirmed))
            .awaitResult()
    }
}

// A document with an invalid ID or time is skipped so that it does not block the whole year.
private fun toSlotOrNull(document: DocumentSnapshot): TalkSlot? = runCatching { toSlot(document) }
    .onFailure { logFirestoreFailure("parse talk slot ${document.id}", it) }
    .getOrNull()

private fun toSlot(document: DocumentSnapshot): TalkSlot = TalkSlot(
    date = LocalDate.parse(document.id),
    time = LocalTime.parse(document.getString("time").orEmpty()),
    weekEventId = document.getString(WEEK_EVENT_ID_FIELD),
    weekEventName = document.getString("weekEventName"),
    talkCancelled = document.getBoolean("talkCancelled") ?: false,
    confirmed = document.getBoolean("confirmed") ?: false,
    talkNumber = document.getLong("talkNumber")?.toInt(),
    talkTitle = document.getString("talkTitle"),
    speakerMemberId = document.getString("speakerMemberId"),
    speakerLastName = document.getString("speakerLastName"),
    speakerFirstName = document.getString("speakerFirstName"),
    chairmanMemberId = document.getString("chairmanMemberId"),
    chairmanLastName = document.getString("chairmanLastName"),
    chairmanFirstName = document.getString("chairmanFirstName"),
    externalSpeakerId = document.getString("externalSpeakerId"),
    speakerCongregation = document.getString("speakerCongregation"),
    note = document.getString("note"),
    requestId = document.getString("requestId"),
)

// LocalTime.toString() returns HH:mm as long as no seconds are set; the rules require exactly this format.
internal fun TalkSlot.toFirestoreFields(): Map<String, Any?> = mapOf(
    "time" to time.toString(),
    "talkCancelled" to talkCancelled,
    "confirmed" to confirmed,
    "note" to note,
    WEEK_EVENT_ID_FIELD to weekEventId,
    "weekEventName" to weekEventName,
    "talkNumber" to talkNumber,
    "talkTitle" to talkTitle,
    "speakerMemberId" to speakerMemberId,
    "speakerLastName" to speakerLastName,
    "speakerFirstName" to speakerFirstName,
    "chairmanMemberId" to chairmanMemberId,
    "chairmanLastName" to chairmanLastName,
    "chairmanFirstName" to chairmanFirstName,
    "externalSpeakerId" to externalSpeakerId,
    "speakerCongregation" to speakerCongregation,
    "requestId" to requestId,
)
