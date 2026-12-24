package de.geosphere.congregationplaner.talk.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface TalkScheduleRepository {
    /** Alle Termine des Kalenderjahres, aufsteigend nach Datum. */
    fun observeYear(congregation: CongregationRef, year: Int): Flow<List<TalkSlot>>

    /**
     * Alle Termine der Versammlung über alle Jahre, aufsteigend nach Datum (Grundlage der Vortragshistorie); mit
     * [from] nur die ab diesem Tag, ältere werden dann nicht geladen.
     */
    fun observeAll(congregation: CongregationRef, from: LocalDate? = null): Flow<List<TalkSlot>>

    /**
     * All slots of all years in date order, read once from the server. A one-time read must not take the first value of
     * [observeYear] or [observeAll]: it may come from a local cache that holds only some of the slots.
     */
    suspend fun loadAll(congregation: CongregationRef): List<TalkSlot>

    /**
     * Die Termine mit Wochenereignis über alle Jahre, aufsteigend nach Datum. Sie dürfen auch freigegebene Mitglieder
     * ohne Planerrolle lesen (Startseite, ADR-0037).
     */
    fun observeWeekEventSlots(congregation: CongregationRef): Flow<List<TalkSlot>>

    suspend fun saveSlot(congregation: CongregationRef, slot: TalkSlot): Result<TalkSlot>

    /** Speichert alle [slots] in einem Schreibvorgang: entweder alle oder keiner (z. B. beim Tauschen). */
    suspend fun saveSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Unit>

    /**
     * Legt nur die Termine aus [slots] an, deren Datum noch keinen Termin hat; bestehende Termine bleiben
     * unverändert. Liefert die Zahl der neu angelegten Termine.
     */
    suspend fun createMissingSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Int>

    suspend fun deleteSlot(congregation: CongregationRef, date: LocalDate): Result<Unit>

    /**
     * Setzt nur das Feld `confirmed` des Termins vom [date]; alle anderen Felder bleiben unverändert. Ein Termin, den
     * es nicht gibt, wird nicht angelegt, sondern meldet einen Fehler.
     */
    suspend fun setConfirmed(congregation: CongregationRef, date: LocalDate, confirmed: Boolean): Result<Unit>
}
