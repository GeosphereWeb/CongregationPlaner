package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.talk_pause_country
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.presentation.common.text
import de.geosphere.congregationplaner.talk.presentation.picker.matchesQuery
import kotlinx.datetime.LocalDate

/**
 * A row in the "talks" area: [availableInCountry] means the talk is valid in the country list today; only then can it
 * be paused. [pause] is the pause of the congregation, [supporting] the period or a hint about the country's pause.
 */
data class CongregationTalkRow(
    val number: Int,
    val title: String,
    val heading: String,
    val availableInCountry: Boolean,
    val pause: TalkPause?,
    val supporting: UiText?,
)

/**
 * The rows by number, filtered by [query] like the talk search but without its date filter: paused talks and talks not
 * valid in the country stay visible. Only talks of the list produce rows.
 */
fun congregationTalkRows(talks: List<Talk>, today: LocalDate, query: String): List<CongregationTalkRow> =
    talks.filter { it.matchesQuery(query, today) }
        .sortedBy { it.number }
        .map { talk ->
            val inCountry = talk.isListedOn(today)
            val countryText = talk.pause?.let { UiText(Res.string.talk_pause_country, listOf(it.text())) }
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
