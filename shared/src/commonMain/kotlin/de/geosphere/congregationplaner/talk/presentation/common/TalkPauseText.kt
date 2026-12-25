package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** The period of a pause in words, e.g. `inaktiv bis 31.05.2027`. */
internal fun TalkPause.text(): String = when {
    from != null && to != null -> "inaktiv ${from.dateText()} – ${to.dateText()}"
    from != null -> "inaktiv ab ${from.dateText()}"
    to != null -> "inaktiv bis ${to.dateText()}"
    else -> "dauerhaft inaktiv"
}

/** A day as `dd.MM.yyyy`, e.g. `31.05.2027`. */
internal fun LocalDate.dateText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}.$year"
