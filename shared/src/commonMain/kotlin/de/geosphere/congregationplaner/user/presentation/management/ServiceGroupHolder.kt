package de.geosphere.congregationplaner.user.presentation.management

import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.usecase.DeleteServiceGroupUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SaveServiceGroupUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The page of one service group; [group] is `null` for a new one. */
data class ServiceGroupEditorState(val name: String = "", val group: ServiceGroup? = null) {
    val isDirty: Boolean get() = name != group?.name.orEmpty()
    val canSave: Boolean get() = isDirty && name.isNotBlank()
}

/** What happens to the [memberCount] members when [group] is deleted. */
internal fun deleteGroupMessage(group: ServiceGroup, memberCount: Int): String =
    "„${group.name}“ wird gelöscht. " + when (memberCount) {
        0 -> "Sie hat keine Mitglieder."
        1 -> "Ihr Mitglied bleibt erhalten, hat danach aber keine Dienstgruppe."
        else -> "Ihre $memberCount Mitglieder bleiben erhalten, haben danach aber keine Dienstgruppe."
    }

@Inject
class ServiceGroupUseCases(val save: SaveServiceGroupUseCase, val delete: DeleteServiceGroupUseCase)

/** Creates, renames and deletes service groups (ADR-0055). */
class ServiceGroupHolder(
    private val store: UiStateStore<UserManagementUiState>,
    private val scope: CoroutineScope,
    private val useCases: ServiceGroupUseCases,
    private val currentUser: () -> AppUser?,
) {
    fun add() = open(ServiceGroupEditorState())

    fun edit(group: ServiceGroup) = open(ServiceGroupEditorState(group.name, group))

    fun rename(name: String) = store.update { state ->
        if (state.isSaving) return@update state
        state.copy(groupEditor = state.groupEditor?.copy(name = name.take(ServiceGroup.MAX_NAME_LENGTH)))
    }

    fun close() = store.update { if (it.isSaving) it else it.copy(groupEditor = null, errorMessage = null) }

    fun save() = run("Die Dienstgruppe konnte nicht gespeichert werden.") { user, editor ->
        useCases.save(user, (editor.group ?: ServiceGroup()).copy(name = editor.name))
    }

    fun delete() = run("Die Dienstgruppe konnte nicht gelöscht werden.") { user, editor ->
        useCases.delete(user, editor.group?.id.orEmpty())
    }

    private fun open(editor: ServiceGroupEditorState) = store.update {
        when {
            !it.canManage -> it.copy(errorMessage = MISSING_PERMISSION_MESSAGE)
            it.isSaving -> it
            else -> it.copy(groupEditor = editor, errorMessage = null)
        }
    }

    private fun run(failureMessage: String, action: suspend (AppUser, ServiceGroupEditorState) -> Result<Any>) {
        val editor = store.value.groupEditor
        val user = currentUser()
        if (editor == null || user == null || store.value.isSaving) return
        store.update { it.copy(isSaving = true, errorMessage = null) }
        scope.launch {
            val result = action(user, editor)
            store.update { state ->
                val finished = state.copy(
                    isSaving = false,
                    // Members changed while saving; an untouched editor must not keep the deleted group.
                    editor = state.editor?.following(state.members, isSaving = false),
                )
                result.fold(
                    onSuccess = { finished.copy(groupEditor = null) },
                    onFailure = { finished.copy(errorMessage = it.message ?: failureMessage) },
                )
            }
        }
    }
}
