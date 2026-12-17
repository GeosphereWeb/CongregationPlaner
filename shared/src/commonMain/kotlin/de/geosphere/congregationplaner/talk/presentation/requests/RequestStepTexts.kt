package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.StepState
import de.geosphere.congregationplaner.talk.domain.model.openStep
import de.geosphere.congregationplaner.talk.presentation.common.weekdayShortName
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Name of a step on the card. */
internal fun stepLabel(step: RequestStep): String = when (step) {
    RequestStep.CONTACTED -> "Kontaktiert"
    RequestStep.DATE_ASSIGNED -> "Termin zugewiesen"
    RequestStep.CONFIRMED -> "Bestätigt"
}

/**
 * The small line under a step, e.g. „Anruf 15.12.“, „So 17.01.“, „2 Versuche“ or „offen“; `null` when nothing is
 * shown (CONFIRMED while another step is open).
 */
internal fun stepDetail(open: OpenRequest, state: StepState): String? = when (state.step) {
    RequestStep.CONTACTED -> {
        val reached = open.request.reachedAttempt
        val count = open.request.contactAttempts.size
        when {
            state.done && reached != null -> "${reached.kind.label} ${reached.date.shortText()}"
            count == 1 -> "1 Versuch"
            count > 1 -> "$count Versuche"
            else -> OPEN
        }
    }
    RequestStep.DATE_ASSIGNED -> open.slot?.takeIf {
        state.done
    }?.let { "${it.date.weekdayShortName()} ${it.date.shortText()}" }
        ?: OPEN
    RequestStep.CONFIRMED -> OPEN.takeIf { open.openStep == RequestStep.CONFIRMED }
}

/** The card actions that move a request forward. */
internal enum class RequestAction { CONTACT, ASSIGN, ACCEPT }

/** The action of the open step, shown as the filled button. */
internal fun primaryAction(open: OpenRequest): RequestAction = when (open.openStep) {
    RequestStep.CONTACTED -> RequestAction.CONTACT
    RequestStep.DATE_ASSIGNED -> RequestAction.ASSIGN
    RequestStep.CONFIRMED -> RequestAction.ACCEPT
}

private const val OPEN = "offen"

private fun LocalDate.shortText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}."
