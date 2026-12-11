package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.Talk
import kotlinx.datetime.LocalDate

internal fun Talk.label(date: LocalDate): String = "$number – ${titleOn(date)}"

/** Nur Vorträge, die am [date] verfügbar sind und zur Eingabe passen ([matchesQuery]). */
internal fun List<Talk>.matching(query: String, date: LocalDate): List<Talk> =
    filter { it.isAvailableOn(date) && it.matchesQuery(query, date) }

/** Die Eingabe passt auf den Anfang der Nummer oder in den Titel am [date]; eine leere Eingabe passt immer. */
internal fun Talk.matchesQuery(query: String, date: LocalDate): Boolean {
    val text = query.trim().lowercase()
    return text.isEmpty() || number.toString().startsWith(text) || titleOn(date).lowercase().contains(text)
}

/**
 * Der Suchtext als frei eingetragener Eintrag (Vortragstitel oder Rednername), der in keiner Liste steht: ohne
 * Leerzeichen am Rand; `null`, wenn er leer oder länger als [maxLength] ist.
 */
internal fun freeEntryOf(query: String, maxLength: Int): String? = query.trim().takeIf {
    it.isNotEmpty() &&
        it.length <= maxLength
}
