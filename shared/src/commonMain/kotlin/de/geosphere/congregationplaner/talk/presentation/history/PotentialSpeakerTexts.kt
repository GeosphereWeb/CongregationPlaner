package de.geosphere.congregationplaner.talk.presentation.history

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.history_ranking
import congregationplaner.shared.generated.resources.history_ranking_half
import congregationplaner.shared.generated.resources.history_speakers_failed
import congregationplaner.shared.generated.resources.history_speakers_loading
import congregationplaner.shared.generated.resources.history_speakers_none
import congregationplaner.shared.generated.resources.history_subtitle
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker

/** The rating (in half stars) as "★ 3.5 / 5" with the separator of the language; `null` without a rating. */
internal fun rankingText(ranking: Int): UiText? {
    if (ranking <= 0) return null
    val res = if (ranking % 2 == 0) Res.string.history_ranking else Res.string.history_ranking_half
    return UiText(res, listOf(ranking / 2, VisitingSpeaker.STARS))
}

/** Congregation and rating below the name, e.g. "Altdorf · ★ 3,5 / 5"; `null` if both are missing. */
internal fun subtitleText(speaker: PotentialSpeaker): UiText? {
    val congregation = speaker.congregation?.let { UiText(Res.string.raw_text, listOf(it)) }
    val ranking = rankingText(speaker.ranking)
    if (congregation == null || ranking == null) return congregation ?: ranking
    return UiText(Res.string.history_subtitle, listOf(congregation, ranking))
}

/** The hint instead of the list: while loading, after an error or when nobody gives the talk; otherwise `null`. */
internal fun potentialSpeakersHint(status: SpeakerLoadStatus, isEmpty: Boolean): UiText? = when {
    status == SpeakerLoadStatus.LOADING -> UiText(Res.string.history_speakers_loading)
    status == SpeakerLoadStatus.FAILED -> UiText(Res.string.history_speakers_failed)
    isEmpty -> UiText(Res.string.history_speakers_none)
    else -> null
}
