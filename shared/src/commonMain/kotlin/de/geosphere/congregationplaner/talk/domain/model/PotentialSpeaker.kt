package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * A speaker who has a talk in their list and could be invited for it. [congregation] only for external speakers;
 * [lastVisit] is `null` if they have never been with us; [ranking] 0 = no rating.
 */
data class PotentialSpeaker(
    val target: RequestTarget,
    val name: String,
    val congregation: String?,
    val lastVisit: LocalDate?,
    val visitCount: Int,
    val ranking: Int,
    val contact: SpeakerContact,
)

/** The possible speakers of a talk: external and own ones separately. */
data class PotentialSpeakers(
    val external: List<PotentialSpeaker> = emptyList(),
    val members: List<PotentialSpeaker> = emptyList(),
) {
    val isEmpty: Boolean get() = external.isEmpty() && members.isEmpty()
}
