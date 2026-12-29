package de.geosphere.congregationplaner.talk.testing

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** In-memory [TalkScheduleRepository]; errors can be set via the `*Result` fields. */
internal class FakeTalkScheduleRepository(slots: List<TalkSlot> = emptyList()) : TalkScheduleRepository {
    val slots = MutableStateFlow(slots)

    var saveResult: Result<Unit> = Result.success(Unit)
    var createMissingResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)
    var confirmResult: Result<Unit> = Result.success(Unit)

    /** Like the desktop query: [observeAll] delivers only the state at subscription. */
    var frozen = false

    /** What the server holds when it differs from the local cache [slots]; `null` = same as [slots]. */
    var serverSlots: List<TalkSlot>? = null

    /** Makes [observeYear] end with this error. */
    var observeError: Throwable? = null

    /** Holds [saveSlot] until the signal is set; so the state during saving can be checked. */
    var saveGate: CompletableDeferred<Unit>? = null

    var requestedCongregation: CongregationRef? = null
        private set
    var requestedYear: Int? = null
        private set

    /** How often [observeAll] was subscribed; every query reads the whole collection on the desktop. */
    var observeAllCalls = 0
        private set

    /** The first days asked for in [observeAll]; `null` = all years. */
    val requestedFrom = mutableListOf<LocalDate?>()
    val savedSlots = mutableListOf<TalkSlot>()
    val createdSlots = mutableListOf<TalkSlot>()
    val deletedDates = mutableListOf<LocalDate>()
    val confirmedUpdates = mutableListOf<Pair<LocalDate, Boolean>>()

    override fun observeYear(congregation: CongregationRef, year: Int): Flow<List<TalkSlot>> {
        requestedCongregation = congregation
        requestedYear = year
        return observeError?.let { error -> flow { throw error } } ?: slots
    }

    override fun observeAll(congregation: CongregationRef, from: LocalDate?): Flow<List<TalkSlot>> {
        requestedCongregation = congregation
        requestedFrom += from
        observeAllCalls++
        return observeError?.let { error -> flow { throw error } } ?: if (frozen) {
            flowOf(slots.value)
        } else {
            slots.map { all -> all.filter { from == null || it.date >= from } }
        }
    }

    override suspend fun loadAll(congregation: CongregationRef): List<TalkSlot> {
        requestedCongregation = congregation
        observeError?.let { throw it }
        return (serverSlots ?: slots.value).sortedBy { it.date }
    }

    /** Holds [loadAssignmentsOf] back until completed. */
    var assignmentsGate: CompletableDeferred<Unit>? = null

    /** Lets [loadAssignmentsOf] fail with this error. */
    var assignmentsError: Throwable? = null

    override suspend fun loadAssignmentsOf(congregation: CongregationRef, memberId: String): List<TalkSlot> {
        assignmentsGate?.await()
        assignmentsError?.let { throw it }
        return loadAll(congregation).filter { it.speakerMemberId == memberId || it.chairmanMemberId == memberId }
    }

    override fun observeWeekEventSlots(congregation: CongregationRef): Flow<List<TalkSlot>> {
        requestedCongregation = congregation
        return observeError?.let { error -> flow { throw error } }
            ?: slots.map { all -> all.filter { it.weekEventId != null } }
    }

    override suspend fun saveSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Unit> {
        requestedCongregation = congregation
        return saveResult.map {
            savedSlots += slots
            this.slots.value = (this.slots.value.filterNot { slot -> slots.any { it.date == slot.date } } + slots)
                .sortedBy { it.date }
        }
    }

    override suspend fun saveSlot(congregation: CongregationRef, slot: TalkSlot): Result<TalkSlot> {
        requestedCongregation = congregation
        saveGate?.await()
        return saveResult.map {
            savedSlots += slot
            slot
        }
    }

    override suspend fun createMissingSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Int> {
        requestedCongregation = congregation
        return createMissingResult.map {
            val existing = this.slots.value.map { slot -> slot.date }.toSet()
            val missing = slots.filter { slot -> slot.date !in existing }
            createdSlots += missing
            this.slots.value = (this.slots.value + missing).sortedBy { slot -> slot.date }
            missing.size
        }
    }

    override suspend fun deleteSlot(congregation: CongregationRef, date: LocalDate): Result<Unit> {
        requestedCongregation = congregation
        return deleteResult.onSuccess { deletedDates += date }
    }

    override suspend fun setConfirmed(
        congregation: CongregationRef,
        date: LocalDate,
        confirmed: Boolean,
    ): Result<Unit> {
        requestedCongregation = congregation
        return confirmResult.onSuccess {
            confirmedUpdates += date to confirmed
            slots.value = slots.value.map { slot -> if (slot.date == date) slot.copy(confirmed = confirmed) else slot }
        }
    }
}
