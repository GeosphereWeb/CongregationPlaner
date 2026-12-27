package de.geosphere.congregationplaner.talk.presentation.history

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.history_group_never
import congregationplaner.shared.generated.resources.history_group_times
import congregationplaner.shared.generated.resources.history_title_expired
import congregationplaner.shared.generated.resources.history_title_unlisted
import congregationplaner.shared.generated.resources.history_title_valid_from
import congregationplaner.shared.generated.resources.talk_pause_congregation
import congregationplaner.shared.generated.resources.talk_pause_country
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.usecase.FrequencyGroup
import de.geosphere.congregationplaner.talk.domain.usecase.SpeakerTalkDays
import de.geosphere.congregationplaner.talk.domain.usecase.TalkHistoryRow
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.dateText
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import de.geosphere.congregationplaner.talk.presentation.common.text
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Heading of a frequency group, e.g. "given 3×". */
internal val FrequencyGroup.title: UiText
    get() = if (count == 0) {
        UiText(Res.string.history_group_never)
    } else {
        UiText(Res.string.history_group_times, listOf(count))
    }

/** The days on which the speaker gave the talk, e.g. `So, 25.10.2026, So, 08.11.2026`. */
internal fun SpeakerTalkDays.daysText(weekdays: List<String>): String =
    days.joinToString(", ") { it.toDisplayText(weekdays) }

/** True if [talk] is in the talk list but not available on [today]. */
internal fun isInactive(talk: Talk?, today: LocalDate): Boolean = talk?.isAvailableOn(today) == false

/**
 * Why [talk] is not free for planning on [today], with period; `null` if it is free or not in the list. The country
 * pause takes precedence, then the validity of the titles, then the pause of the congregation.
 */
internal fun blockedReason(talk: Talk?, today: LocalDate): UiText? {
    val countryPause = talk?.pause?.takeIf { it.covers(today) }
    return when {
        talk == null -> null
        countryPause != null -> UiText(Res.string.talk_pause_country, listOf(countryPause.text()))
        talk.versions.none { it.covers(today) } -> titleReason(talk, today)
        else -> talk.congregationPause?.takeIf { it.covers(today) }
            ?.let { UiText(Res.string.talk_pause_congregation, listOf(it.text())) }
    }
}

/** No title applies on [today]: the next start, otherwise the first day after the last end. */
private fun titleReason(talk: Talk, today: LocalDate): UiText {
    val nextStart = talk.versions.mapNotNull { it.validFrom }.filter { it > today }.minOrNull()
    val lastEnd = talk.versions.mapNotNull { it.validTo }.filter { it < today }.maxOrNull()
    return when {
        nextStart != null -> UiText(Res.string.history_title_valid_from, listOf(nextStart.dateText()))
        lastEnd != null -> UiText(
            Res.string.history_title_expired,
            listOf(lastEnd.plus(1, DateTimeUnit.DAY).dateText()),
        )
        else -> UiText(Res.string.history_title_unlisted)
    }
}

/** The "how long ago" chip of the row: last day and number of all days from the history (CP-191). */
internal fun TalkHistoryRow.badge(today: LocalDate): RecencyBadge =
    recencyBadgeOf(entry?.lastHeldOn, entry?.heldOn?.size ?: 0, today)
