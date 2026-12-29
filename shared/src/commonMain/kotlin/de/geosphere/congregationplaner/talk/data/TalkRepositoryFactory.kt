package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.talk.domain.repository.ExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.talk.domain.repository.WeekEventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

expect fun createTalkScheduleRepository(): TalkScheduleRepository

expect fun createWeekEventRepository(): WeekEventRepository

expect fun createTalkCatalogRepository(): TalkCatalogRepository

expect fun createExternalSpeakerDirectoryRepository(): ExternalSpeakerDirectoryRepository

expect fun createTalkPlanningSettingsRepository(): TalkPlanningSettingsRepository

expect fun createSpeakerRequestRepository(): SpeakerRequestRepository

internal const val TALK_SCHEDULE_SUBCOLLECTION = "talkSchedule"

/** Open speaker requests; only planners and helpers read them (ADR-0039). */
internal const val TALK_REQUESTS_SUBCOLLECTION = "talkRequests"

/** Settings of the congregation; the cut-off dates of the planning assistant are in [TALK_PLANNING_SETTINGS_ID]. */
internal const val SETTINGS_SUBCOLLECTION = "settings"
internal const val TALK_PLANNING_SETTINGS_ID = "talkPlanning"
internal const val SPEAKER_FREE_SINCE_FIELD = "speakerFreeSince"
internal const val TALK_FREE_SINCE_FIELD = "talkFreeSince"
internal const val TALK_PAUSES_FIELD = "talkPauses"
internal const val PAUSE_FIELD = "pause"
internal const val PAUSE_FROM_FIELD = "from"
internal const val PAUSE_TO_FIELD = "to"

/** Directory of external speakers (circuit → congregation → speaker), maintained per own congregation. */
internal const val EXTERNAL_CIRCUITS_SUBCOLLECTION = "externalCircuits"
internal const val EXTERNAL_CONGREGATIONS_SUBCOLLECTION = "externalCongregations"
internal const val VISITING_SPEAKERS_SUBCOLLECTION = "visitingSpeakers"

/** Week events of a country; they apply to all congregations of the country (ADR-0034). */
internal const val WEEK_EVENTS_SUBCOLLECTION = "weekEvents"

/** Talk list of a country; the document ID is the talk number (ADR-0034). */
internal const val TALK_CATALOG_SUBCOLLECTION = "talkCatalog"

internal val CountryRef.weekEventsPath: String get() = "$documentPath/$WEEK_EVENTS_SUBCOLLECTION"

internal val CountryRef.talkCatalogPath: String get() = "$documentPath/$TALK_CATALOG_SUBCOLLECTION"

internal val CongregationRef.talkSchedulePath: String get() = "$documentPath/$TALK_SCHEDULE_SUBCOLLECTION"

internal val CongregationRef.talkRequestsPath: String get() = "$documentPath/$TALK_REQUESTS_SUBCOLLECTION"

internal val CongregationRef.settingsPath: String get() = "$documentPath/$SETTINGS_SUBCOLLECTION"

internal val CongregationRef.externalCircuitsPath: String get() = "$documentPath/$EXTERNAL_CIRCUITS_SUBCOLLECTION"

internal val CongregationRef.externalCongregationsPath: String
    get() = "$documentPath/$EXTERNAL_CONGREGATIONS_SUBCOLLECTION"

internal val CongregationRef.visitingSpeakersPath: String get() = "$documentPath/$VISITING_SPEAKERS_SUBCOLLECTION"

/** Firestore field of the week event of a slot; members read only slots in which it is set. */
internal const val WEEK_EVENT_ID_FIELD = "weekEventId"

/** The document IDs of the year are ISO dates and therefore ordered lexicographically. */
internal fun yearIdRange(year: Int): ClosedRange<String> =
    LocalDate(year, 1, 1).toString()..LocalDate(year + 1, 1, 1).minus(1, DateTimeUnit.DAY).toString()

fun unavailableTalkScheduleRepository(platform: String): TalkScheduleRepository = object : TalkScheduleRepository {
    private fun <T> unavailable(): Result<T> =
        Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

    override fun observeYear(congregation: CongregationRef, year: Int): Flow<List<TalkSlot>> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override fun observeAll(congregation: CongregationRef, from: LocalDate?): Flow<List<TalkSlot>> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override suspend fun loadAll(congregation: CongregationRef): List<TalkSlot> =
        throw UnsupportedOperationException("Firestore is not configured for $platform.")

    override suspend fun loadAssignmentsOf(congregation: CongregationRef, memberId: String): List<TalkSlot> =
        throw UnsupportedOperationException("Firestore is not configured for $platform.")

    override fun observeWeekEventSlots(congregation: CongregationRef): Flow<List<TalkSlot>> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override suspend fun saveSlot(congregation: CongregationRef, slot: TalkSlot): Result<TalkSlot> = unavailable()

    override suspend fun saveSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Unit> = unavailable()

    override suspend fun createMissingSlots(congregation: CongregationRef, slots: List<TalkSlot>): Result<Int> =
        unavailable()

    override suspend fun deleteSlot(congregation: CongregationRef, date: LocalDate): Result<Unit> = unavailable()

    override suspend fun setConfirmed(
        congregation: CongregationRef,
        date: LocalDate,
        confirmed: Boolean,
    ): Result<Unit> = unavailable()
}

fun unavailableWeekEventRepository(platform: String): WeekEventRepository = object : WeekEventRepository {
    private fun <T> unavailable(): Result<T> =
        Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

    override fun observeWeekEvents(country: CountryRef): Flow<List<WeekEvent>> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override suspend fun save(country: CountryRef, event: WeekEvent): Result<WeekEvent> = unavailable()

    override suspend fun delete(country: CountryRef, id: String): Result<Unit> = unavailable()
}

fun unavailableTalkCatalogRepository(platform: String): TalkCatalogRepository = object : TalkCatalogRepository {
    private fun <T> unavailable(): Result<T> =
        Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

    override fun observeTalks(country: CountryRef): Flow<List<Talk>> = flow {
        throw UnsupportedOperationException("Firestore is not configured for $platform.")
    }

    override suspend fun save(country: CountryRef, talk: Talk): Result<Talk> = unavailable()

    override suspend fun delete(country: CountryRef, number: Int): Result<Unit> = unavailable()

    override suspend fun setPause(country: CountryRef, number: Int, pause: TalkPause?): Result<Unit> = unavailable()
}

fun unavailableExternalSpeakerDirectoryRepository(platform: String): ExternalSpeakerDirectoryRepository =
    object : ExternalSpeakerDirectoryRepository {
        private fun <T> unavailable(): Result<T> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))

        private fun <T> unavailableFlow(): Flow<List<T>> = flow {
            throw UnsupportedOperationException("Firestore is not configured for $platform.")
        }

        override fun observeCircuits(congregation: CongregationRef): Flow<List<ExternalCircuit>> = unavailableFlow()

        override fun observeCongregations(congregation: CongregationRef): Flow<List<ExternalCongregation>> =
            unavailableFlow()

        override fun observeSpeakers(congregation: CongregationRef): Flow<List<VisitingSpeaker>> = unavailableFlow()

        override suspend fun saveCircuit(
            congregation: CongregationRef,
            circuit: ExternalCircuit,
        ): Result<ExternalCircuit> = unavailable()

        override suspend fun saveCongregation(
            congregation: CongregationRef,
            externalCongregation: ExternalCongregation,
        ): Result<ExternalCongregation> = unavailable()

        override suspend fun saveSpeaker(
            congregation: CongregationRef,
            speaker: VisitingSpeaker,
        ): Result<VisitingSpeaker> = unavailable()

        override suspend fun deleteCircuit(congregation: CongregationRef, id: String): Result<Unit> = unavailable()

        override suspend fun deleteCongregation(congregation: CongregationRef, id: String): Result<Unit> = unavailable()

        override suspend fun deleteSpeaker(congregation: CongregationRef, id: String): Result<Unit> = unavailable()
    }

fun unavailableTalkPlanningSettingsRepository(platform: String): TalkPlanningSettingsRepository =
    object : TalkPlanningSettingsRepository {
        override fun observe(congregation: CongregationRef): Flow<TalkPlanningSettings> = flow {
            throw UnsupportedOperationException("Firestore is not configured for $platform.")
        }

        override suspend fun save(
            congregation: CongregationRef,
            settings: TalkPlanningSettings,
        ): Result<TalkPlanningSettings> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))
    }

/** A stored date (`yyyy-MM-dd`); a missing or invalid one counts as not set. */
internal fun parseSettingsDate(value: String?): LocalDate? =
    value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/**
 * A stored pause from its two text fields; `null` means: a date is invalid or the end is before the start. A missing
 * field is an open end.
 */
internal fun parseTalkPause(from: String?, to: String?): TalkPause? {
    val fromDate = from?.let { parseSettingsDate(it) ?: return null }
    val toDate = to?.let { parseSettingsDate(it) ?: return null }
    return TalkPause(fromDate, toDate).takeIf { it.isValid }
}

/** The pauses from the stored entries (number as text, start, end); faulty entries are missing. */
internal fun talkPausesOf(entries: List<Triple<String, String?, String?>>): Map<Int, TalkPause> =
    entries.mapNotNull { (key, from, to) ->
        val number = key.toIntOrNull()?.takeIf { it in 1..Talk.MAX_NUMBER } ?: return@mapNotNull null
        parseTalkPause(from, to)?.let { number to it }
    }.toMap()

/** A stored title version; without a title it is skipped, invalid dates count as open. */
internal fun talkVersionOrNull(title: String?, validFrom: String?, validTo: String?): TalkVersion? =
    title?.let { TalkVersion(it, parseSettingsDate(validFrom), parseSettingsDate(validTo)) }

fun unavailableSpeakerRequestRepository(platform: String): SpeakerRequestRepository =
    object : SpeakerRequestRepository {
        override fun observeRequests(congregation: CongregationRef): Flow<List<SpeakerRequest>> = flow {
            throw UnsupportedOperationException("Firestore is not configured for $platform.")
        }

        override suspend fun commit(congregation: CongregationRef, write: ScheduleWrite): Result<Unit> =
            Result.failure(UnsupportedOperationException("Firestore is not configured for $platform."))
    }
