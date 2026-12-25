package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.Talk
import kotlinx.datetime.LocalDate

internal fun Talk.label(date: LocalDate): String = "$number – ${titleOn(date)}"

/** Only talks that are available on [date] and match the input ([matchesQuery]). */
internal fun List<Talk>.matching(query: String, date: LocalDate): List<Talk> =
    filter { it.isAvailableOn(date) && it.matchesQuery(query, date) }

/** The input matches the beginning of the number or the title on [date]; an empty input always matches. */
internal fun Talk.matchesQuery(query: String, date: LocalDate): Boolean {
    val text = query.trim().lowercase()
    return text.isEmpty() || number.toString().startsWith(text) || titleOn(date).lowercase().contains(text)
}

/**
 * The search text as a freely entered entry (talk title or speaker name) that is in no list: without surrounding
 * blanks; `null` if it is empty or longer than [maxLength].
 */
internal fun freeEntryOf(query: String, maxLength: Int): String? = query.trim().takeIf {
    it.isNotEmpty() &&
        it.length <= maxLength
}
