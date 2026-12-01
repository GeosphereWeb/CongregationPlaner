package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Die externen Redner als Auswahl für die Vortragsplanung: Name, Versammlung mit Kreis und ihre Vorträge.
 * Redner, deren Versammlung fehlt, werden übersprungen.
 */
@Inject
class ObserveExternalSpeakersUseCase(private val observeDirectory: ObserveExternalDirectoryUseCase) {
    operator fun invoke(user: AppUser): Flow<List<ExternalSpeaker>> = observeDirectory(user).map { directory ->
        val congregations = directory.congregations.associateBy { it.id }
        val circuitNames = directory.circuits.associate { it.id to it.name }
        directory.speakers.mapNotNull { speaker ->
            congregations[speaker.congregationId]?.let { congregation ->
                ExternalSpeaker(
                    speaker.id,
                    speaker.lastName,
                    speaker.firstName,
                    congregation.name,
                    speaker.mobilePhone,
                    speaker.landlinePhone,
                    speaker.talkNumbers,
                    speaker.excludedFromPlanning,
                    congregationId = congregation.id,
                    circuitId = congregation.circuitId,
                    circuitName = circuitNames[congregation.circuitId].orEmpty(),
                    email = speaker.email,
                    ranking = speaker.ranking,
                )
            }
        }
    }
}
