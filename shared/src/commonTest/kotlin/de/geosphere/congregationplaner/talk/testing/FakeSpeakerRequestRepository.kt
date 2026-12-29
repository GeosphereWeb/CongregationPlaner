package de.geosphere.congregationplaner.talk.testing

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory [SpeakerRequestRepository]; [commit] affects the requests here and the slots in [schedule] so that tests
 * can check the state after the batch. All batches are in [writes].
 */
internal class FakeSpeakerRequestRepository(
    requests: List<SpeakerRequest> = emptyList(),
    val schedule: FakeTalkScheduleRepository = FakeTalkScheduleRepository(),
) : SpeakerRequestRepository {
    val requests = MutableStateFlow(requests)
    val writes = mutableListOf<ScheduleWrite>()
    var commitResult: Result<Unit> = Result.success(Unit)

    /** Like the desktop query between two fetches: writes appear only at the next query. */
    var frozen = false

    override fun observeRequests(congregation: CongregationRef): Flow<List<SpeakerRequest>> =
        if (frozen) flowOf(requests.value) else requests

    /** What the server holds when it differs from the local cache [requests]; `null` = same as [requests]. */
    var serverRequests: List<SpeakerRequest>? = null

    /** Lets [loadRequests] fail, e.g. offline. */
    var loadError: Throwable? = null

    override suspend fun loadRequests(congregation: CongregationRef): List<SpeakerRequest> {
        loadError?.let { throw it }
        return serverRequests ?: requests.value
    }

    // Writing slots follows the settings of [schedule] (saveResult, saveGate) and records there as well, so that
    // existing
    // editor tests stay the same.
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
