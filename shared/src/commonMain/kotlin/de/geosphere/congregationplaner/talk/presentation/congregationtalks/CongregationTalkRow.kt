package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.presentation.common.text
import de.geosphere.congregationplaner.talk.presentation.picker.matchesQuery
import kotlinx.datetime.LocalDate

/**
 * Eine Zeile im Bereich „Vorträge“: [availableInCountry] heißt, der Vortrag gilt heute in der Landesliste; nur dann
 * lässt er sich pausieren. [pause] ist die Pause der Versammlung, [supporting] der Zeitraum dazu oder ein Hinweis auf
 * die Pause des Landes.
 */
data class CongregationTalkRow(
    val number: Int,
    val title: String,
    val heading: String,
    val availableInCountry: Boolean,
    val pause: TalkPause?,
    val supporting: String?,
)

/**
 * Die Zeilen nach Nummer, gefiltert nach [query] wie die Vortragssuche, aber ohne deren Datumsfilter: pausierte und im
 * Land nicht gültige Vorträge bleiben sichtbar. Nur Vorträge der Liste ergeben Zeilen.
 */
fun congregationTalkRows(talks: List<Talk>, today: LocalDate, query: String): List<CongregationTalkRow> =
    talks.filter { it.matchesQuery(query, today) }
        .sortedBy { it.number }
        .map { talk ->
            val inCountry = talk.isListedOn(today)
            val countryText = talk.pause?.let { "Land: ${it.text()}" }
            val title = talk.titleOn(today)
            CongregationTalkRow(
                number = talk.number,
                title = title,
                heading = "${talk.number} – $title",
                availableInCountry = inCountry,
                pause = talk.congregationPause,
                supporting = if (inCountry) talk.congregationPause?.text() ?: countryText else countryText,
            )
        }
