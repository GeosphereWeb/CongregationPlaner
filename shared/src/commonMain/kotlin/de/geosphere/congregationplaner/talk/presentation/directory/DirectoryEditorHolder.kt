package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker

/** Opens, changes and closes the entry in the detail. */
class DirectoryEditorHolder(private val store: UiStateStore<ExternalDirectoryUiState>) {
    fun newCircuit() = open(ExternalDirectoryEditor.Circuit(ExternalCircuit(name = "")))

    fun newCongregation(circuitId: String) =
        open(ExternalDirectoryEditor.Congregation(ExternalCongregation(circuitId = circuitId, name = "")))

    fun newSpeaker(congregationId: String) =
        open(ExternalDirectoryEditor.Speaker(VisitingSpeaker(congregationId = congregationId, lastName = ""), ""))

    fun select(circuit: ExternalCircuit) = open(ExternalDirectoryEditor.Circuit(circuit, circuit))

    fun select(congregation: ExternalCongregation) =
        open(ExternalDirectoryEditor.Congregation(congregation, congregation))

    fun select(speaker: VisitingSpeaker) =
        open(ExternalDirectoryEditor.Speaker(speaker, speaker.talkNumbers.toText(), speaker))

    /** While saving, the editor stays unchanged, otherwise the result would overwrite the inputs. */
    fun update(editor: ExternalDirectoryEditor) = store.update {
        if (it.isSaving || it.editor == null || !it.canPlan) it else it.copy(editor = editor)
    }

    fun close() = store.update { it.copy(editor = null, errorMessage = null).withoutContactsState() }

    /** Discards changes but keeps the saved entry open; a new entry is closed. */
    fun discard() = store.update { state -> state.copy(editor = state.editor?.reverted(), errorMessage = null) }

    private fun open(editor: ExternalDirectoryEditor) {
        val state = store.value
        // Whoever may only view opens existing entries; only the planner creates new ones (without ID).
        val allowed = if (editor.id == null) state.canPlan else state.canView
        if (state.isSaving || state.isDeleting || !allowed) return
        store.update { it.copy(editor = editor, errorMessage = null).withoutContactsState() }
    }
}

/**
 * Another entry starts without message and without a running copy into the phone book; this also frees a button whose
 * permission dialog never answers (activity recreated, e.g. dark mode switched).
 */
private fun ExternalDirectoryUiState.withoutContactsState() = copy(isSavingContact = false, contactsMessage = null)

/** The saved state of the entry; `null` for a new entry. */
internal fun ExternalDirectoryEditor.reverted(): ExternalDirectoryEditor? = when (this) {
    is ExternalDirectoryEditor.Circuit -> original?.let { copy(circuit = it) }
    is ExternalDirectoryEditor.Congregation -> original?.let { copy(congregation = it) }
    is ExternalDirectoryEditor.Speaker -> original?.let { copy(speaker = it, talksText = it.talkNumbers.toText()) }
}
