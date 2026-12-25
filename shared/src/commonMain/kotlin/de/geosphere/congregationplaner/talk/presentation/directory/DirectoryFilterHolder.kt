package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.presentation.state.UiStateStore

/** Narrows the list to circuits and congregations; every choice applies immediately. */
class DirectoryFilterHolder(private val store: UiStateStore<ExternalDirectoryUiState>) {
    /** Selects or deselects a circuit; congregations of other circuits are dropped. */
    fun toggleCircuit(circuitId: String) =
        store.update { it.copy(filter = it.filter.toggleCircuit(it.directory, circuitId)) }

    fun toggleCongregation(congregationId: String) =
        store.update { it.copy(filter = it.filter.toggleCongregation(congregationId)) }

    fun clearCircuits() = store.update { it.copy(filter = it.filter.copy(circuitIds = emptySet())) }

    fun clearCongregations() =
        store.update { it.copy(filter = it.filter.copy(congregationIds = emptySet()), congregationQuery = "") }

    /** The speaker search as in "choose speaker": family name, first name or congregation. */
    fun searchSpeakers(query: String) = store.update { it.copy(speakerQuery = query) }

    /** The search for a congregation name; it narrows the selection from the second letter. */
    fun searchCongregations(query: String) = store.update { it.copy(congregationQuery = query) }
}
