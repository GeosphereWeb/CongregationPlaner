package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/** Changes to slots and requests that succeed or fail together. */
data class ScheduleWrite(
    val saveSlots: List<TalkSlot> = emptyList(),
    val deleteSlotDates: List<LocalDate> = emptyList(),
    val saveRequests: List<SpeakerRequest> = emptyList(),
    val deleteRequestIds: List<String> = emptyList(),
)

/** The open speaker requests of the congregation in `talkRequests` (ADR-0039). */
interface SpeakerRequestRepository {
    fun observeRequests(congregation: CongregationRef): Flow<List<SpeakerRequest>>

    /** One read that bypasses a local cache where there is one; for background checks without a listener. */
    suspend fun loadRequests(congregation: CongregationRef): List<SpeakerRequest> =
        observeRequests(congregation).first()

    /** Writes everything in [write] in one batch: all or nothing. */
    suspend fun commit(congregation: CongregationRef, write: ScheduleWrite): Result<Unit>
}
