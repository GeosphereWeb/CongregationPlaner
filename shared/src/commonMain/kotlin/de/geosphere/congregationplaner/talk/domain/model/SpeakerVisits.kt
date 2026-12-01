package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/** Wie oft und wann zuletzt ein externer Redner bei uns war oder eingeplant ist (CP-193). */
data class SpeakerVisits(val lastVisit: LocalDate, val count: Int)

/** Die Besuche je externem Redner (`externalSpeakerId`); abgesagte Vorträge zählen nicht, ein Tag zählt einmal. */
fun speakerVisitsOf(slots: List<TalkSlot>): Map<String, SpeakerVisits> = visitsBy(slots) { it.externalSpeakerId }

/** Die Besuche je eigenem Redner (`speakerMemberId`), nach denselben Regeln wie [speakerVisitsOf]. */
fun memberVisitsOf(slots: List<TalkSlot>): Map<String, SpeakerVisits> = visitsBy(slots) { it.speakerMemberId }

private fun visitsBy(slots: List<TalkSlot>, speakerOf: (TalkSlot) -> String?): Map<String, SpeakerVisits> = slots
    .filter { !it.talkCancelled }
    .mapNotNull { slot -> speakerOf(slot)?.let { it to slot.date } }
    .groupBy({ it.first }, { it.second })
    .mapValues { (_, days) -> SpeakerVisits(days.max(), days.distinct().size) }
