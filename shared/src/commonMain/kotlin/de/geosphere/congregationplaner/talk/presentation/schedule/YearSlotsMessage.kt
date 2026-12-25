package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.congregation.presentation.toInputValue
import de.geosphere.congregationplaner.talk.domain.usecase.YearSlotsResult
import kotlinx.datetime.LocalTime

/** Feedback after "create year": how many slots are new and how many already existed. */
internal fun yearSlotsMessage(year: Int, result: YearSlotsResult): String = when {
    result.created == 0 -> "Für $year waren schon alle ${termine(result.alreadyExisting)} angelegt."
    result.alreadyExisting == 0 -> "${termine(result.created)} für $year angelegt."
    else -> "${termine(result.created)} für $year angelegt, ${result.alreadyExisting} waren schon vorhanden."
}

/** Feedback after "change time": on how many slots the new time was set. */
internal fun yearTimeMessage(year: Int, changed: Int, time: LocalTime): String = when (changed) {
    0 -> "Alle Termine $year hatten schon ${time.toInputValue()} Uhr."
    else -> "Uhrzeit von ${terminen(changed)} in $year auf ${time.toInputValue()} Uhr geändert."
}

private fun termine(count: Int): String = if (count == 1) "1 Termin" else "$count Termine"

private fun terminen(count: Int): String = if (count == 1) "1 Termin" else "$count Terminen"
