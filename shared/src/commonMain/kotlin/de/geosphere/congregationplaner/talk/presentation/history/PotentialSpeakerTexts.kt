package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker

/** Die Bewertung (in halben Sternen) als „★ 3,5 / 5“; `null` ohne Bewertung. */
internal fun rankingText(ranking: Int): String? {
    if (ranking <= 0) return null
    val stars = if (ranking % 2 == 0) "${ranking / 2}" else "${ranking / 2},5"
    return "★ $stars / ${VisitingSpeaker.STARS}"
}

/** Versammlung und Bewertung unter dem Namen, z. B. „Altdorf · ★ 3,5 / 5“; `null`, wenn beides fehlt. */
internal fun subtitleText(speaker: PotentialSpeaker): String? =
    listOfNotNull(speaker.congregation, rankingText(speaker.ranking)).joinToString(" · ").ifEmpty { null }

/** Der Hinweis statt der Liste: beim Laden, nach einem Fehler oder wenn niemand den Vortrag hält; sonst `null`. */
internal fun potentialSpeakersHint(status: SpeakerLoadStatus, isEmpty: Boolean): String? = when {
    status == SpeakerLoadStatus.LOADING -> "Redner werden geladen …"
    status == SpeakerLoadStatus.FAILED -> "Redner konnten nicht geladen werden."
    isEmpty -> "Kein Redner hat diesen Vortrag in seiner Liste."
    else -> null
}
