package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.presentation.directory.DirectoryFilter
import de.geosphere.congregationplaner.talk.presentation.directory.filtered

/**
 * The circuits and congregations of these speakers, each once and sorted by name, for the filter of the speaker
 * picker. Only places with an offered speaker appear; speakers without a known congregation add nothing.
 */
internal fun List<ExternalSpeaker>.pickerDirectory(): ExternalDirectory {
    val placed = filter { it.congregationId.isNotEmpty() }
    return ExternalDirectory(
        circuits = placed.distinctBy { it.circuitId }
            .map { ExternalCircuit(it.circuitId, it.circuitName) }
            .sortedWith(compareBy({ it.name }, { it.id })),
        congregations = placed.distinctBy { it.congregationId }
            .map { ExternalCongregation(it.congregationId, it.circuitId, it.congregationName) }
            .sortedWith(compareBy({ it.name }, { it.id })),
    )
}

/** The speakers in the chosen circuits and congregations, in their order; an inactive [filter] keeps all. */
internal fun List<ExternalSpeaker>.inFilter(filter: DirectoryFilter): List<ExternalSpeaker> {
    if (!filter.isActive) return this
    val shown = pickerDirectory().filtered(filter).congregations.map { it.id }.toSet()
    return filter { it.congregationId in shown }
}

/**
 * The external speakers the picker lists: in the chosen places and matching [query]. The place filter runs first,
 * because it reads the places from the list it gets and would ignore places the search already removed.
 */
internal fun List<ExternalSpeaker>.pickerExternal(query: String, filter: DirectoryFilter): List<ExternalSpeaker> =
    inFilter(filter).matchingExternal(query)
