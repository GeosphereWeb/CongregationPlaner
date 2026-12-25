package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * Cut-off dates of the planning assistant of a congregation from `…/congregation/{id}/settings/talkPlanning`: a speaker
 * or a talk scheduled on a day from the cut-off date on is not suggested. `null` means: no block. [talkPauses] are the
 * pauses the congregation has set for individual talks (number).
 */
data class TalkPlanningSettings(
    val speakerFreeSince: LocalDate? = null,
    val talkFreeSince: LocalDate? = null,
    val talkPauses: Map<Int, TalkPause> = emptyMap(),
) {
    /**
     * The first day the suggestions need slots from: the earlier of both dates. `null` = no limit, because a missing
     * date does not limit its list.
     */
    val slotsNeededFrom: LocalDate?
        get() = if (speakerFreeSince == null || talkFreeSince == null) null else minOf(speakerFreeSince, talkFreeSince)
}
