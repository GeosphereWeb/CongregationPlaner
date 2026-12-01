package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate

/**
 * Ein Redner, der einen Vortrag in seiner Liste hat und dazu eingeladen werden könnte. [congregation] nur bei externen
 * Rednern; [lastVisit] ist `null`, wenn er noch nie bei uns war; [ranking] 0 = keine Bewertung.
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

/** Die möglichen Redner eines Vortrags: externe und eigene getrennt. */
data class PotentialSpeakers(
    val external: List<PotentialSpeaker> = emptyList(),
    val members: List<PotentialSpeaker> = emptyList(),
) {
    val isEmpty: Boolean get() = external.isEmpty() && members.isEmpty()
}
