package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkHistoryEntry
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate

/** A talk of the talk list with its history; [entry] is `null` if it has never been given. */
data class TalkHistoryRow(val talk: Talk, val entry: TalkHistoryEntry?)

/** The talks given [count] times; `0` is the group of those never given. */
data class FrequencyGroup(val count: Int, val rows: List<TalkHistoryRow>)

/** The overview of the history: [rows] by number, [groups] by frequency. */
data class TalkHistoryOverview(
    val rows: List<TalkHistoryRow> = emptyList(),
    val groups: List<FrequencyGroup> = emptyList(),
) {
    val neverHeldCount: Int get() = rows.count { it.entry == null }
}

/**
 * Assigns each talk of the list its history (by number) and groups by frequency: most frequent first, never given
 * last, within a group by number.
 */
@Inject
class BuildTalkHistoryOverviewUseCase {
    operator fun invoke(talks: List<Talk>, history: List<TalkHistoryEntry>): TalkHistoryOverview {
        val byNumber = history.associateBy { it.talkNumber }
        val rows = talks.sortedBy { it.number }.map { TalkHistoryRow(it, byNumber[it.number]) }
        val groups = rows.groupBy { it.entry?.heldOn?.size ?: 0 }
            .map { (count, grouped) -> FrequencyGroup(count, grouped.sortedBy { it.talk.number }) }
            .sortedWith(compareBy({ it.count == 0 }, { -it.count }))
        return TalkHistoryOverview(rows, groups)
    }
}

/**
 * The days on which the speaker gave the talk [talkNumber], newest first; [talk] is missing if it is no longer in the
 * list.
 */
data class SpeakerTalkDays(val talkNumber: Int, val talk: Talk?, val days: List<LocalDate>)

/** What a speaker has given: their talks by number with the days. */
data class SpeakerHistory(val speaker: String, val talks: List<SpeakerTalkDays>)

/**
 * The speakers whose name contains [query] (from [MIN_LENGTH] characters, ignoring case), with their talks and days.
 * The names come from the history; members and guests are found alike.
 */
@Inject
class SearchSpeakerHistoryUseCase {
    operator fun invoke(talks: List<Talk>, history: List<TalkHistoryEntry>, query: String): List<SpeakerHistory> {
        val search = query.trim().takeIf { isActive(it) } ?: return emptyList()
        val byNumber = talks.associateBy { it.number }
        val heldBySpeaker = linkedMapOf<String, MutableList<SpeakerTalkDays>>()
        for (entry in history) {
            entry.speakers.entries.filter { it.value.contains(search, ignoreCase = true) }
                .groupBy({ it.value }, { it.key })
                .forEach { (speaker, days) ->
                    heldBySpeaker.getOrPut(speaker) { mutableListOf() } +=
                        SpeakerTalkDays(entry.talkNumber, byNumber[entry.talkNumber], days.sortedDescending())
                }
        }
        return heldBySpeaker.map { (speaker, held) -> SpeakerHistory(speaker, held.sortedBy { it.talkNumber }) }
            .sortedBy { it.speaker.lowercase() }
    }

    /** The search only runs from [MIN_LENGTH] characters on. */
    fun isActive(query: String): Boolean = query.trim().length >= MIN_LENGTH

    companion object {
        const val MIN_LENGTH = 2
    }
}
