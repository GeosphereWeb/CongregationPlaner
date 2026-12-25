package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * When speakers and talks were last scheduled (across all slots, past or future) and which of them are blocked by the
 * cut-off dates from [settings]: blocked is whoever is scheduled on a day from the cut-off date on.
 *
 * Members and external speakers count via their ID, talks via their number; freely entered speakers and talks have
 * none and are therefore neither counted nor blocked. [talkHeldCount] is the number of days per talk,
 * [externalVisitCount] that per external speaker.
 */
data class PlanningUsage(
    val settings: TalkPlanningSettings = TalkPlanningSettings(),
    val memberLastPlanned: Map<String, LocalDate> = emptyMap(),
    val externalLastPlanned: Map<String, LocalDate> = emptyMap(),
    val talkLastPlanned: Map<Int, LocalDate> = emptyMap(),
    val talkHeldCount: Map<Int, Int> = emptyMap(),
    val externalVisitCount: Map<String, Int> = emptyMap(),
) {
    fun isMemberBlocked(memberId: String): Boolean = blocks(memberLastPlanned[memberId], settings.speakerFreeSince)

    fun isExternalBlocked(id: String): Boolean = blocks(externalLastPlanned[id], settings.speakerFreeSince)

    fun isTalkBlocked(number: Int): Boolean = blocks(talkLastPlanned[number], settings.talkFreeSince)

    private fun blocks(lastPlanned: LocalDate?, freeSince: LocalDate?): Boolean =
        lastPlanned != null && freeSince != null && lastPlanned >= freeSince
}

/**
 * The usage from all [slots]. The slot on [excludedDate] (the one being edited) does not count, so that its own
 * assignment does not block it; cancelled talks count neither for the talk nor for the speaker.
 */
fun planningUsageOf(slots: List<TalkSlot>, settings: TalkPlanningSettings, excludedDate: LocalDate?): PlanningUsage {
    val held = slots.filter { !it.talkCancelled && it.date != excludedDate }
    return PlanningUsage(
        settings = settings,
        memberLastPlanned = held.latestBy { it.speakerMemberId },
        externalLastPlanned = held.latestBy { it.externalSpeakerId },
        talkLastPlanned = held.latestBy { it.talkNumber },
        talkHeldCount = held.mapNotNull { slot -> slot.talkNumber?.let { it to slot.date } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, dates) -> dates.distinct().size },
        externalVisitCount = speakerVisitsOf(held).mapValues { it.value.count },
    )
}

private fun <K> List<TalkSlot>.latestBy(key: (TalkSlot) -> K?): Map<K, LocalDate> = mapNotNull { slot ->
    key(slot)?.let { it to slot.date }
}.groupBy({ it.first }, { it.second }).mapValues { (_, dates) -> dates.max() }
