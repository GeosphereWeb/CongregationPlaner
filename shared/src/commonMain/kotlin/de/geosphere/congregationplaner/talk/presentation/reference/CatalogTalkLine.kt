package de.geosphere.congregationplaner.talk.presentation.reference

import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.common.text
import kotlinx.datetime.LocalDate

/**
 * A card of the country list: [unavailable] means no title version applies today; [pauseText] is the period of the
 * country pause the switch controls.
 */
data class CatalogTalkLine(val title: String, val unavailable: Boolean, val pauseText: UiText?)

/** The card for [talk] on [today]; the pause does not count as "not available", it has its own text. */
fun catalogTalkLine(talk: Talk, today: LocalDate): CatalogTalkLine = CatalogTalkLine(
    title = "${talk.number} – ${talk.titleOn(today)}",
    unavailable = talk.versions.none { it.covers(today) },
    pauseText = talk.pause?.text(),
)
