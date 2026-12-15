package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate

/**
 * Die Seite „Pause“ eines Vortrags: der Zeitraum, den Planer oder Administrator gerade bearbeitet. [savedFrom] und
 * [savedTo] sind die Werte beim Öffnen; `copy` behält sie.
 */
data class TalkPauseEditor(
    val number: Int,
    val from: LocalDate?,
    val to: LocalDate?,
    val savedFrom: LocalDate? = from,
    val savedTo: LocalDate? = to,
) {
    val title: String get() = "Pause für Nr. $number"
    val isValid: Boolean get() = TalkPause(from, to).isValid
    val isDirty: Boolean get() = from != savedFrom || to != savedTo
}

/** Was die Seite „Pause“ auslösen kann. */
internal data class TalkPauseActions(
    val onFromChange: (LocalDate?) -> Unit = {},
    val onToChange: (LocalDate?) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
