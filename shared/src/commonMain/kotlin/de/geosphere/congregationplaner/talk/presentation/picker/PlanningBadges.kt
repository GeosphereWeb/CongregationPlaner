package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import kotlinx.datetime.LocalDate

/** The "how long ago" chip for the talk [number] from the same usage that is also used for sorting (CP-191). */
internal fun PlanningUsage.talkBadge(number: Int, today: LocalDate): RecencyBadge? =
    suggestionBadge(talkLastPlanned[number], talkHeldCount[number] ?: 0, today)

/** "How long not here" chip of an external speaker: last scheduled day and number of visits (CP-193). */
internal fun PlanningUsage.externalBadge(id: String, today: LocalDate): RecencyBadge? =
    suggestionBadge(externalLastPlanned[id], externalVisitCount[id] ?: 0, today)

/** The "how long ago" chip; none without a day when older slots are not loaded: "nie" would then be wrong. */
private fun PlanningUsage.suggestionBadge(lastPlanned: LocalDate?, count: Int, today: LocalDate): RecencyBadge? =
    if (lastPlanned == null && settings.slotsNeededFrom != null) null else recencyBadgeOf(lastPlanned, count, today)
