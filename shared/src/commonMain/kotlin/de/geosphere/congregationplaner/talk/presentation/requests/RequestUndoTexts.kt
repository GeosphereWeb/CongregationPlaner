package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.presentation.common.weekdayShortName
import kotlinx.datetime.LocalDate

/** Message after accepting, e.g. „Huber, Stefan bestätigt für So, 17.01.“. */
internal fun acceptedText(open: OpenRequest): String {
    val name = open.speakerDisplayName ?: "Der Redner"
    val day = open.slot?.date?.let { " für ${it.longDayText()}" }.orEmpty()
    return "$name bestätigt$day"
}

/** Title of the question before taking a step back. */
internal fun revertTitle(step: RequestStep): String = "„${stepLabel(step)}“ zurücknehmen?"

/** What taking [step] back does. */
internal fun revertMessage(open: OpenRequest, step: RequestStep): String = when (step) {
    RequestStep.CONTACTED -> "Der Kontaktversuch mit „Erreicht“ wird gelöscht. Die anderen Versuche bleiben im Verlauf."
    RequestStep.DATE_ASSIGNED -> "${open.slot?.date?.longDayText() ?: "Der Tag"} wird wieder frei. " +
        "Redner und Vortrag bleiben in der Anfrage."
    RequestStep.CONFIRMED -> ""
}

/** The snackbar message for [undo]. */
internal fun undoText(undo: RequestUndo): String = when (undo) {
    is RequestUndo.Accepted -> acceptedText(undo.open)
    is RequestUndo.ContactReverted -> "„${stepLabel(
        RequestStep.CONTACTED,
    )}“ für ${undo.open.nameOrDefault()} zurückgenommen"
    is RequestUndo.DateReleased ->
        "${undo.open.nameOrDefault()}: ${undo.open.slot?.date?.longDayText() ?: "Der Tag"} wieder frei"
}

private fun OpenRequest.nameOrDefault(): String = speakerDisplayName ?: "Ohne Redner"

private fun LocalDate.longDayText(): String = "${weekdayShortName()}, ${shortText()}"
