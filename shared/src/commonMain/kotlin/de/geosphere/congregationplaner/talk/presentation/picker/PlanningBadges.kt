package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import kotlinx.datetime.LocalDate

/** Der Chip „wie lange her“ für den Vortrag [number] aus derselben Nutzung, nach der auch sortiert wird (CP-191). */
internal fun PlanningUsage.talkBadge(number: Int, today: LocalDate): RecencyBadge? =
    suggestionBadge(talkLastPlanned[number], talkHeldCount[number] ?: 0, today)

/** Chip „wie lange nicht da“ eines externen Redners: letzter eingeplanter Tag und Zahl der Besuche (CP-193). */
internal fun PlanningUsage.externalBadge(id: String, today: LocalDate): RecencyBadge? =
    suggestionBadge(externalLastPlanned[id], externalVisitCount[id] ?: 0, today)

/** Der Chip „wie lange her“; ohne Tag keiner, wenn ältere Termine nicht geladen sind: „nie“ wäre dann falsch. */
private fun PlanningUsage.suggestionBadge(lastPlanned: LocalDate?, count: Int, today: LocalDate): RecencyBadge? =
    if (lastPlanned == null && settings.slotsNeededFrom != null) null else recencyBadgeOf(lastPlanned, count, today)
