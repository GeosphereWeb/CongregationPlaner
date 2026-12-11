package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.picker.matchesQuery
import kotlinx.datetime.LocalDate

/**
 * Eine Zeile im Bereich „Vorträge“: [availableInCountry] heißt, der Vortrag gilt heute in der Landesliste; nur dann
 * lässt er sich ab- und einschalten. [disabled] heißt, die Versammlung hat ihn abgeschaltet.
 */
data class CongregationTalkRow(
    val number: Int,
    val title: String,
    val availableInCountry: Boolean,
    val disabled: Boolean,
)

/**
 * Die Zeilen nach Nummer, gefiltert nach [query] wie die Vortragssuche, aber ohne deren Datumsfilter: abgeschaltete
 * und im Land nicht gültige Vorträge bleiben sichtbar. Nur Vorträge der Liste ergeben Zeilen.
 */
fun congregationTalkRows(talks: List<Talk>, today: LocalDate, query: String): List<CongregationTalkRow> =
    talks.filter { it.matchesQuery(query, today) }
        .sortedBy { it.number }
        .map { talk ->
            CongregationTalkRow(
                number = talk.number,
                title = talk.titleOn(today),
                availableInCountry = talk.copy(disabledHere = false).isAvailableOn(today),
                disabled = talk.disabledHere,
            )
        }
