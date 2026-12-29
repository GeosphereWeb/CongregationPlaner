package de.geosphere.congregationplaner.talk.domain.model

/** The steps of a request in their base order. */
enum class RequestStep { CONTACTED, DATE_ASSIGNED, CONFIRMED }

data class StepState(val step: RequestStep, val done: Boolean)

/**
 * The steps as the card shows them: done ones first, open ones after, each group in base order. A skipped step (day
 * assigned, speaker not yet reached) thus moves to the back. CONFIRMED is never done, because an accepted request
 * leaves the list.
 */
fun OpenRequest.steps(): List<StepState> {
    val all = RequestStep.entries.map { step ->
        val done = when (step) {
            RequestStep.CONTACTED -> request.reachedAttempt != null
            RequestStep.DATE_ASSIGNED -> slot != null
            RequestStep.CONFIRMED -> false
        }
        StepState(step, done)
    }
    return all.filter { it.done } + all.filterNot { it.done }
}

/** The step to do next. */
val OpenRequest.openStep: RequestStep get() = steps().first { !it.done }.step

/** A done step can be taken back, except CONFIRMED, which removes the request from the list. */
fun OpenRequest.canRevert(step: RequestStep): Boolean =
    step != RequestStep.CONFIRMED && steps().any { it.step == step && it.done }

/** Filters the list by the open step. */
enum class RequestFilter {
    ALL,
    CONTACT,
    DATE,
    CONFIRM,

    /** Set aside for later; these requests are in no other filter. */
    DEFERRED,
    ;

    fun matches(open: OpenRequest): Boolean = if (open.isDeferred) {
        this == DEFERRED
    } else {
        when (this) {
            ALL -> true
            CONTACT -> open.openStep == RequestStep.CONTACTED
            DATE -> open.openStep == RequestStep.DATE_ASSIGNED
            CONFIRM -> open.openStep == RequestStep.CONFIRMED
            DEFERRED -> false
        }
    }
}

fun filterCounts(items: List<OpenRequest>): Map<RequestFilter, Int> =
    RequestFilter.entries.associateWith { filter -> items.count(filter::matches) }
