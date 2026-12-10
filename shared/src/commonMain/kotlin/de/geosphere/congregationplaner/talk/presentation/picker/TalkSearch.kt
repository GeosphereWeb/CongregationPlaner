package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.Talk
import kotlinx.datetime.LocalDate

internal fun Talk.label(date: LocalDate): String = "$number – ${titleOn(date)}"

/** Nur Vorträge, die am [date] verfügbar sind; die Eingabe passt auf den Anfang der Nummer oder in den Titel. */
internal fun List<Talk>.matching(query: String, date: LocalDate): List<Talk> {
    val text = query.trim().lowercase()
    return filter { talk ->
        talk.isAvailableOn(date) &&
            (text.isEmpty() || talk.number.toString().startsWith(text) || talk.titleOn(date).lowercase().contains(text))
    }
}

/**
 * Der Suchtext als frei eingetragener Eintrag (Vortragstitel oder Rednername), der in keiner Liste steht: ohne
 * Leerzeichen am Rand; `null`, wenn er leer oder länger als [maxLength] ist.
 */
internal fun freeEntryOf(query: String, maxLength: Int): String? = query.trim().takeIf {
    it.isNotEmpty() &&
        it.length <= maxLength
}
