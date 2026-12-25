package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/** How often and when last an external speaker was with us or is scheduled (CP-193). */
data class SpeakerVisits(val lastVisit: LocalDate, val count: Int)

/** The visits per external speaker (`externalSpeakerId`); cancelled talks do not count, a day counts once. */
fun speakerVisitsOf(slots: List<TalkSlot>): Map<String, SpeakerVisits> = visitsBy(slots) { it.externalSpeakerId }

/** The visits per own speaker (`speakerMemberId`), by the same rules as [speakerVisitsOf]. */
fun memberVisitsOf(slots: List<TalkSlot>): Map<String, SpeakerVisits> = visitsBy(slots) { it.speakerMemberId }

private fun visitsBy(slots: List<TalkSlot>, speakerOf: (TalkSlot) -> String?): Map<String, SpeakerVisits> = slots
    .filter { !it.talkCancelled }
    .mapNotNull { slot -> speakerOf(slot)?.let { it to slot.date } }
    .groupBy({ it.first }, { it.second })
    .mapValues { (_, days) -> SpeakerVisits(days.max(), days.distinct().size) }
