package de.geosphere.congregationplaner.talk.testing

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * In-Memory-[SpeakerRequestRepository]; [commit] wirkt auf die Anfragen hier und auf die Termine in [schedule], damit
 * Tests den Zustand nach dem Batch prüfen können. Alle Batches stehen in [writes].
 */
internal class FakeSpeakerRequestRepository(
    requests: List<SpeakerRequest> = emptyList(),
    val schedule: FakeTalkScheduleRepository = FakeTalkScheduleRepository(),
) : SpeakerRequestRepository {
    val requests = MutableStateFlow(requests)
    val writes = mutableListOf<ScheduleWrite>()
    var commitResult: Result<Unit> = Result.success(Unit)

    /** Wie die Desktop-Abfrage zwischen zwei Abrufen: Schreiben erscheint erst bei der nächsten Abfrage. */
    var frozen = false

    override fun observeRequests(congregation: CongregationRef): Flow<List<SpeakerRequest>> =
        if (frozen) flowOf(requests.value) else requests

    /** What the server holds when it differs from the local cache [requests]; `null` = same as [requests]. */
    var serverRequests: List<SpeakerRequest>? = null

    override suspend fun loadRequests(congregation: CongregationRef): List<SpeakerRequest> =
        serverRequests ?: requests.value

    // Termine schreiben folgt den Einstellungen von [schedule] (saveResult, saveGate) und zeichnet dort mit auf, damit
    // bestehende Tests des Editors gleich bleiben.
    override suspend fun commit(congregation: CongregationRef, write: ScheduleWrite): Result<Unit> {
        if (write.saveSlots.isNotEmpty()) schedule.saveGate?.await()
        val slotResult = if (write.saveSlots.isNotEmpty()) schedule.saveResult else Result.success(Unit)
        return commitResult.mapCatching { slotResult.getOrThrow() }.onSuccess {
            writes += write
            schedule.savedSlots += write.saveSlots
            schedule.deletedDates += write.deleteSlotDates
            val savedDates = write.saveSlots.map { it.date }.toSet()
            schedule.slots.value = (
                schedule.slots.value.filterNot { it.date in savedDates || it.date in write.deleteSlotDates } +
                    write.saveSlots
                ).sortedBy { it.date }
            val savedIds = write.saveRequests.map { it.id }.toSet()
            requests.value = requests.value.filterNot { it.id in savedIds || it.id in write.deleteRequestIds } +
                write.saveRequests
        }
    }
}
