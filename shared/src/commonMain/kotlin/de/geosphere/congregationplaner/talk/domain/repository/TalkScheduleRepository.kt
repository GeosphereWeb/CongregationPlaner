package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface TalkScheduleRepository {
    /** All slots of the calendar year, ascending by date. */
    fun observeYear(congregation: CongregationRef, year: Int): Flow<List<TalkSlot>>

    /**
     * All slots of the congregation across all years, ascending by date (basis of the talk history); with [from] only
     * those from this day on, older ones are then not loaded.
     */
    fun observeAll(congregation: CongregationRef, from: LocalDate? = null): Flow<List<TalkSlot>>

    /**
     * All slots of all years in date order, read once from the server. A one-time read must not take the first value of
     * [observeYear] or [observeAll]: it may come from a local cache that holds only some of the slots.
     */
    suspend fun loadAll(congregation: CongregationRef): List<TalkSlot>

    /**
     * The slots in which the member is speaker or chairman, ascending by date, read once from the server: a cache could
     * miss some of them.
     */
    suspend fun loadAssignmentsOf(congregation: CongregationRef, memberId: String): List<TalkSlot>

    /**
     * The slots with a week event across all years, ascending by date. Approved members without planner role may read
     * them too (home page, ADR-0037).
     */
    fun observeWeekEventSlots(congregation: CongregationRef): Flow<List<TalkSlot>>

    suspend fun saveSlot(congregation: CongregationRef, slot: TalkSlot): Result<TalkSlot>

    /** Saves all [slots] in one write: all or none (e.g. when swapping). */
    suspend fun saveSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Unit>

    /**
     * Creates only the slots from [slots] whose date has no slot yet; existing slots stay unchanged. Returns the number
     * of
     * newly created slots.
     */
    suspend fun createMissingSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Int>

    suspend fun deleteSlot(congregation: CongregationRef, date: LocalDate): Result<Unit>

    /**
     * Sets only the field `confirmed` of the slot on [date]; all other fields stay unchanged. A slot that does not
     * exist
     * is not created but reports an error.
     */
    suspend fun setConfirmed(congregation: CongregationRef, date: LocalDate, confirmed: Boolean): Result<Unit>
}
