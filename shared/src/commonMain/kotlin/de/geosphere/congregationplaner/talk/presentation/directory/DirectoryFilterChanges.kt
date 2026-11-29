package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory

/** The filter after (un)checking a circuit: chosen congregations that belong to none of the chosen circuits go. */
internal fun DirectoryFilter.toggleCircuit(directory: ExternalDirectory, circuitId: String): DirectoryFilter {
    val circuits = circuitIds.toggled(circuitId)
    val kept = congregationIds.filter { id ->
        circuits.isEmpty() || directory.congregations.firstOrNull { it.id == id }?.circuitId in circuits
    }
    return DirectoryFilter(circuits, kept.toSet())
}

/** The filter without chosen circuits ("Alle Kreise"). */
internal fun DirectoryFilter.withoutCircuits() = copy(circuitIds = emptySet())

/** The filter without chosen congregations ("Alle Versammlungen"). */
internal fun DirectoryFilter.withoutCongregations() = copy(congregationIds = emptySet())

/** The filter reduced to circuits and congregations that [directory] still has. */
internal fun DirectoryFilter.within(directory: ExternalDirectory) = DirectoryFilter(
    circuitIds = circuitIds.filter { id -> directory.circuits.any { it.id == id } }.toSet(),
    congregationIds = congregationIds.filter { id -> directory.congregations.any { it.id == id } }.toSet(),
)

internal fun DirectoryFilter.toggleCongregation(congregationId: String) =
    copy(congregationIds = congregationIds.toggled(congregationId))

private fun Set<String>.toggled(id: String): Set<String> = if (id in this) this - id else this + id
