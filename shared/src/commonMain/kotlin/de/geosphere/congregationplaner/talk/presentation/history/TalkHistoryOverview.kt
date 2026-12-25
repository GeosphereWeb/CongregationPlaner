package de.geosphere.congregationplaner.talk.presentation.history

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

/** Heading of a frequency group, e.g. "3× gehalten". */
internal val FrequencyGroup.title: String get() = if (count == 0) "Noch nie gehalten" else "$count× gehalten"

/** The days on which the speaker gave the talk, e.g. `So, 25.10.2026, So, 08.11.2026`. */
internal fun SpeakerTalkDays.daysText(): String = days.joinToString(", ") { it.toDisplayText() }

/** True if [talk] is in the talk list but not available on [today]. */
internal fun isInactive(talk: Talk?, today: LocalDate): Boolean = talk?.isAvailableOn(today) == false

/**
 * Why [talk] is not free for planning on [today], with period; `null` if it is free or not in the list. The country
 * pause takes precedence, then the validity of the titles, then the pause of the congregation.
 */
internal fun blockedReason(talk: Talk?, today: LocalDate): String? {
    val countryPause = talk?.pause?.takeIf { it.covers(today) }
    return when {
        talk == null -> null
        countryPause != null -> "Land: ${countryPause.text()}"
        talk.versions.none { it.covers(today) } -> titleReason(talk, today)
        else -> talk.congregationPause?.takeIf { it.covers(today) }?.let { "Versammlung: ${it.text()}" }
    }
}

/** No title applies on [today]: the next start, otherwise the first day after the last end. */
private fun titleReason(talk: Talk, today: LocalDate): String {
    val nextStart = talk.versions.mapNotNull { it.validFrom }.filter { it > today }.minOrNull()
    val lastEnd = talk.versions.mapNotNull { it.validTo }.filter { it < today }.maxOrNull()
    return when {
        nextStart != null -> "Titel gültig ab ${nextStart.dateText()}"
        lastEnd != null -> "Titel nicht mehr gültig seit ${lastEnd.plus(1, DateTimeUnit.DAY).dateText()}"
        else -> "nicht in der Vortragsliste"
    }
}

/** The "how long ago" chip of the row: last day and number of all days from the history (CP-191). */
internal fun TalkHistoryRow.badge(today: LocalDate): RecencyBadge =
    recencyBadgeOf(entry?.lastHeldOn, entry?.heldOn?.size ?: 0, today)
