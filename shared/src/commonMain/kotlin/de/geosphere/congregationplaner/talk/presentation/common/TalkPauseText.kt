package de.geosphere.congregationplaner.talk.presentation.common

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.talk_pause_between
import congregationplaner.shared.generated.resources.talk_pause_forever
import congregationplaner.shared.generated.resources.talk_pause_from
import congregationplaner.shared.generated.resources.talk_pause_until
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** The period of a pause in words, e.g. "inactive until 31.05.2027". */
internal fun TalkPause.text(): UiText = when {
    from != null && to != null -> UiText(Res.string.talk_pause_between, listOf(from.dateText(), to.dateText()))
    from != null -> UiText(Res.string.talk_pause_from, listOf(from.dateText()))
    to != null -> UiText(Res.string.talk_pause_until, listOf(to.dateText()))
    else -> UiText(Res.string.talk_pause_forever)
}

/** A day as `dd.MM.yyyy`, e.g. `31.05.2027`. */
internal fun LocalDate.dateText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}.$year"
