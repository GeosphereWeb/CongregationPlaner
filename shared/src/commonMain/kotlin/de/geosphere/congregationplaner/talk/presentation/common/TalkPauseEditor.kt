package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate

/**
 * The "pause" page of a talk: the period the planner or administrator is currently editing. [savedFrom] and [savedTo]
 * are the values at opening; `copy` keeps them.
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

/** What the "pause" page can trigger. */
internal data class TalkPauseActions(
    val onFromChange: (LocalDate?) -> Unit = {},
    val onToChange: (LocalDate?) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
