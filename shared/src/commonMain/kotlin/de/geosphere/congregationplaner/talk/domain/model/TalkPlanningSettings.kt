package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * Stichtage des Planungsassistenten einer Versammlung aus `…/congregation/{id}/settings/talkPlanning`: Ein Redner bzw.
 * ein Vortrag, der an einem Tag ab dem Stichtag eingeplant ist, wird nicht vorgeschlagen. `null` heißt: keine Sperre.
 * [talkPauses] sind die Pausen, die die Versammlung für einzelne Vorträge (Nummer) festgelegt hat.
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
