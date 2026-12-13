package de.geosphere.congregationplaner.talk.presentation.reference

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.common.text
import kotlinx.datetime.LocalDate

/**
 * Eine Karte der Landesliste: [unavailable] heißt, keine Titelvariante gilt heute; [pauseText] ist der Zeitraum der
 * Landespause, die der Schalter steuert.
 */
data class CatalogTalkLine(val title: String, val unavailable: Boolean, val pauseText: String?)

/** Die Karte zu [talk] am [today]; die Pause zählt nicht als „nicht verfügbar“, sie steht als eigener Text da. */
fun catalogTalkLine(talk: Talk, today: LocalDate): CatalogTalkLine = CatalogTalkLine(
    title = "${talk.number} – ${talk.titleOn(today)}",
    unavailable = talk.versions.none { it.covers(today) },
    pauseText = talk.pause?.text(),
)
