package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Der Zeitraum einer Pause in Worten, z. B. `inaktiv bis 31.05.2027`. */
internal fun TalkPause.text(): String = when {
    from != null && to != null -> "inaktiv ${from.dateText()} – ${to.dateText()}"
    from != null -> "inaktiv ab ${from.dateText()}"
    to != null -> "inaktiv bis ${to.dateText()}"
    else -> "dauerhaft inaktiv"
}

/** Ein Tag als `dd.MM.yyyy`, z. B. `31.05.2027`. */
internal fun LocalDate.dateText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}.$year"
