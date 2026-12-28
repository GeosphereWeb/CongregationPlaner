package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_delete_circuit_failed
import congregationplaner.shared.generated.resources.directory_delete_congregation_failed
import congregationplaner.shared.generated.resources.directory_delete_speaker_failed
import congregationplaner.shared.generated.resources.directory_save_circuit_failed
import congregationplaner.shared.generated.resources.directory_save_congregation_failed
import congregationplaner.shared.generated.resources.directory_save_speaker_failed
import congregationplaner.shared.generated.resources.directory_talk_numbers_invalid
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteExternalCircuitUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteExternalCongregationUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteVisitingSpeakerUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveExternalCircuitUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveExternalCongregationUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveVisitingSpeakerUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** The use cases that write the directory. */
@Inject
class DirectoryChangeUseCases(
    val saveCircuit: SaveExternalCircuitUseCase,
    val saveCongregation: SaveExternalCongregationUseCase,
    val saveSpeaker: SaveVisitingSpeakerUseCase,
    val deleteCircuit: DeleteExternalCircuitUseCase,
    val deleteCongregation: DeleteExternalCongregationUseCase,
    val deleteSpeaker: DeleteVisitingSpeakerUseCase,
)

/** Saves and deletes circuits, congregations and speakers; the list takes over the result immediately (ADR-0006). */
class DirectoryChangesHolder(
    private val store: UiStateStore<ExternalDirectoryUiState>,
    private val scope: CoroutineScope,
    private val useCases: DirectoryChangeUseCases,
    private val currentUser: () -> AppUser?,
) {
    fun save() {
        val state = store.value
        if (state.isSaving || state.isDeleting) return
        when (val editor = state.editor) {
            is ExternalDirectoryEditor.Circuit ->
                run(SAVE, Res.string.directory_save_circuit_failed, { useCases.saveCircuit(it, editor.circuit) }) {
                        current,
                        saved,
                    ->
                    current.withDirectory { it.copy(circuits = it.circuits.upsert(saved) { c -> c.id }) }
                        .copy(editor = ExternalDirectoryEditor.Circuit(saved, saved))
                }

            is ExternalDirectoryEditor.Congregation -> run(
                SAVE,
                Res.string.directory_save_congregation_failed,
                { useCases.saveCongregation(it, editor.congregation) },
            ) { current, saved ->
                current.withDirectory { it.copy(congregations = it.congregations.upsert(saved) { c -> c.id }) }
                    .copy(editor = ExternalDirectoryEditor.Congregation(saved, saved))
            }

            is ExternalDirectoryEditor.Speaker -> saveSpeaker(editor)
            null -> Unit
        }
    }

    fun delete(circuit: ExternalCircuit) = run(DELETE, Res.string.directory_delete_circuit_failed, {
        useCases.deleteCircuit(it, circuit.id)
    }) { current, _ ->
        current.withDirectory { it.copy(circuits = it.circuits.filterNot { c -> c.id == circuit.id }) }
            .closing { it is ExternalDirectoryEditor.Circuit && it.id == circuit.id }
    }

    fun delete(congregation: ExternalCongregation) = run(
        DELETE,
        Res.string.directory_delete_congregation_failed,
        { useCases.deleteCongregation(it, congregation.id) },
    ) { current, _ ->
        current.withDirectory { it.copy(congregations = it.congregations.filterNot { c -> c.id == congregation.id }) }
            .closing { it is ExternalDirectoryEditor.Congregation && it.id == congregation.id }
    }

    fun delete(speaker: VisitingSpeaker) = run(DELETE, Res.string.directory_delete_speaker_failed, {
        useCases.deleteSpeaker(it, speaker.id)
    }) { current, _ ->
        current.withDirectory { it.copy(speakers = it.speakers.filterNot { s -> s.id == speaker.id }) }
            .closing { it is ExternalDirectoryEditor.Speaker && it.id == speaker.id }
    }

    private fun saveSpeaker(editor: ExternalDirectoryEditor.Speaker) {
        val numbers = parseTalkNumbers(editor.talksText)
        if (numbers == null) {
            store.update { it.copy(errorMessage = UiText(Res.string.directory_talk_numbers_invalid)) }
            return
        }
        run(
            SAVE,
            Res.string.directory_save_speaker_failed,
            { useCases.saveSpeaker(it, editor.speaker.copy(talkNumbers = numbers)) },
        ) { current, saved ->
            current.withDirectory { it.copy(speakers = it.speakers.upsert(saved) { s -> s.id }) }
                .copy(editor = ExternalDirectoryEditor.Speaker(saved, saved.talkNumbers.toText(), saved))
        }
    }

    /** Runs [call]; [deleting] distinguishes which marker is running. Afterwards [onDone] takes over the result. */
    private fun <T> run(
        deleting: Boolean,
        failureMessage: StringResource,
        call: suspend (AppUser) -> Result<T>,
        onDone: (ExternalDirectoryUiState, T) -> ExternalDirectoryUiState,
    ) {
        val user = currentUser() ?: return
        if (deleting && (store.value.isSaving || store.value.isDeleting)) return
        store.update { it.busy(deleting, true).copy(errorMessage = null) }
        scope.launch {
            val result = call(user)
            store.update { state ->
                result.fold(
                    onSuccess = { onDone(state, it).busy(deleting, false) },
                    onFailure = { state.busy(deleting, false).copy(errorMessage = it.messageOr(failureMessage)) },
                )
            }
        }
    }

    private companion object {
        const val SAVE = false
        const val DELETE = true
    }
}

private fun ExternalDirectoryUiState.busy(deleting: Boolean, busy: Boolean) =
    if (deleting) copy(isDeleting = busy) else copy(isSaving = busy)

private fun ExternalDirectoryUiState.withDirectory(change: (ExternalDirectory) -> ExternalDirectory) =
    copy(directory = change(directory))

private fun ExternalDirectoryUiState.closing(matches: (ExternalDirectoryEditor) -> Boolean) =
    copy(editor = editor?.takeUnless(matches))
