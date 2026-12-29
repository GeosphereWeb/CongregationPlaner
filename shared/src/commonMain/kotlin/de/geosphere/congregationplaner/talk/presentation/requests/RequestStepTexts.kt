package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_step_attempts
import congregationplaner.shared.generated.resources.request_step_confirmed
import congregationplaner.shared.generated.resources.request_step_contacted
import congregationplaner.shared.generated.resources.request_step_date
import congregationplaner.shared.generated.resources.request_step_day
import congregationplaner.shared.generated.resources.request_step_one_attempt
import congregationplaner.shared.generated.resources.request_step_open
import congregationplaner.shared.generated.resources.request_step_reached
import de.geosphere.congregationplaner.presentation.text.ShortWeekday
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.StepState
import de.geosphere.congregationplaner.talk.domain.model.openStep
import de.geosphere.congregationplaner.talk.presentation.common.textRes
import org.jetbrains.compose.resources.StringResource

/** Name of a step on the card. */
internal fun stepLabel(step: RequestStep): StringResource = when (step) {
    RequestStep.CONTACTED -> Res.string.request_step_contacted
    RequestStep.DATE_ASSIGNED -> Res.string.request_step_date
    RequestStep.CONFIRMED -> Res.string.request_step_confirmed
}

/**
 * The small line under a step, e.g. „Anruf 15.12.“, „So 17.01.“, „2 Versuche“ or „offen“; `null` when nothing is
 * shown (CONFIRMED while another step is open).
 */
internal fun stepDetail(open: OpenRequest, state: StepState): UiText? = when (state.step) {
    RequestStep.CONTACTED -> {
        val reached = open.request.reachedAttempt
        val count = open.request.contactAttempts.size
        when {
            state.done && reached != null ->
                UiText(Res.string.request_step_reached, listOf(UiText(reached.kind.textRes), reached.date.shortText()))
            count == 1 -> UiText(Res.string.request_step_one_attempt)
            count > 1 -> UiText(Res.string.request_step_attempts, listOf(count.toString()))
            else -> OPEN
        }
    }
    RequestStep.DATE_ASSIGNED -> open.slot?.takeIf { state.done }
        ?.let { UiText(Res.string.request_step_day, listOf(ShortWeekday(it.date), it.date.shortText())) }
        ?: OPEN
    RequestStep.CONFIRMED -> OPEN.takeIf { open.openStep == RequestStep.CONFIRMED }
}

/** The card actions that move a request forward. */
internal enum class RequestAction { CONTACT, ASSIGN, ACCEPT, RESUME }

/** The action of the open step, shown as the filled button. */
internal fun primaryAction(open: OpenRequest): RequestAction = if (open.isDeferred) {
    RequestAction.RESUME
} else {
    when (open.openStep) {
        RequestStep.CONTACTED -> RequestAction.CONTACT
        RequestStep.DATE_ASSIGNED -> RequestAction.ASSIGN
        RequestStep.CONFIRMED -> RequestAction.ACCEPT
    }
}

private val OPEN = UiText(Res.string.request_step_open)
