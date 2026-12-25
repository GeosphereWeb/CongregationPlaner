package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker

/** The rating (in half stars) as "★ 3,5 / 5"; `null` without a rating. */
internal fun rankingText(ranking: Int): String? {
    if (ranking <= 0) return null
    val stars = if (ranking % 2 == 0) "${ranking / 2}" else "${ranking / 2},5"
    return "★ $stars / ${VisitingSpeaker.STARS}"
}

/** Congregation and rating below the name, e.g. "Altdorf · ★ 3,5 / 5"; `null` if both are missing. */
internal fun subtitleText(speaker: PotentialSpeaker): String? =
    listOfNotNull(speaker.congregation, rankingText(speaker.ranking)).joinToString(" · ").ifEmpty { null }

/** The hint instead of the list: while loading, after an error or when nobody gives the talk; otherwise `null`. */
internal fun potentialSpeakersHint(status: SpeakerLoadStatus, isEmpty: Boolean): String? = when {
    status == SpeakerLoadStatus.LOADING -> "Redner werden geladen …"
    status == SpeakerLoadStatus.FAILED -> "Redner konnten nicht geladen werden."
    isEmpty -> "Kein Redner hat diesen Vortrag in seiner Liste."
    else -> null
}
