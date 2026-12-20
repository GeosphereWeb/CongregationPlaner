package de.geosphere.congregationplaner.user.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.usecase.EditMessageTemplatesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.MessageTemplateEdit
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMessageTemplatesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SaveMessageTemplatesUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Die offene Seite einer Vorlage: [index] ist ihre Stelle in der Liste (`null` für eine neue), [original] der Stand
 * beim Öffnen, [template] die Eingaben. Eine neue Vorlage lässt sich gleich speichern, eine vorhandene erst geändert;
 * [isDirty] (für die Rückfrage beim Schließen) gilt erst nach einer Eingabe.
 */
data class TemplateDraft(
    val index: Int?,
    val original: MessageTemplate,
    val template: MessageTemplate,
    val isValid: Boolean,
) {
    val isNew: Boolean get() = index == null
    val isDirty: Boolean get() = template != original
    val canSave: Boolean get() = (isNew || isDirty) && isValid

    /** „Als Standard“ speichert nur die Reihenfolge; mit offenen Eingaben gingen sie verloren, also erst speichern. */
    val canMakeDefault: Boolean get() = index != null && index > 0 && !isDirty
}

/**
 * Die eigenen WhatsApp-Vorlagen: [saved] ist der gespeicherte Stand, die erste ist Standard. Jede Aktion speichert
 * sofort; nur die Seite einer Vorlage ([draft]) sammelt Eingaben bis „Speichern“. Was erlaubt ist, entscheidet der
 * [EditMessageTemplatesUseCase].
 */
data class MessageTemplatesUiState(
    val saved: List<MessageTemplate> = emptyList(),
    val draft: TemplateDraft? = null,
    val canAddTemplate: Boolean = false,
    val canRemoveTemplate: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
) {
    val canSaveDraft: Boolean get() = draft?.canSave == true && !isSaving
    val canAdd: Boolean get() = canAddTemplate && !isSaving
    val canRemove: Boolean get() = canRemoveTemplate && !isSaving
}

private const val CHANGED_ELSEWHERE =
    "Die Vorlagen wurden inzwischen auf einem anderen Gerät geändert. Bitte die Seite schließen und neu öffnen."

@Inject
class MessageTemplatesViewModel(
    private val observeTemplates: ObserveMessageTemplatesUseCase,
    private val saveTemplates: SaveMessageTemplatesUseCase,
    private val editTemplates: EditMessageTemplatesUseCase,
) : ViewModel() {
    private var user: AppUser? = null
    private var observeJob: Job? = null
    private val mutableUiState = MutableStateFlow(MessageTemplatesUiState())
    val uiState = mutableUiState.asStateFlow()

    /** Übernimmt den gespeicherten Stand; eine offene Seite behält ihre Eingaben. */
    fun onUserChanged(newUser: AppUser) {
        if (user?.uid == newUser.uid && user?.congregation == newUser.congregation) {
            user = newUser
            return
        }
        user = newUser
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeTemplates(newUser).collect { saved -> mutableUiState.update { it.withSaved(saved) } }
        }
    }

    fun openTemplate(index: Int) = mutableUiState.update { state ->
        val template = state.saved.getOrNull(index)
        if (state.isSaving || template == null) {
            state
        } else {
            state.copy(draft = TemplateDraft(index, template, template, isValid = true), message = null)
        }
    }

    fun openNewTemplate() = mutableUiState.update { state ->
        if (!state.canAdd) return@update state
        val template = editTemplates.newTemplate(state.saved)
        state.copy(draft = TemplateDraft(null, template, template, isValid = true), message = null)
    }

    fun editDraft(template: MessageTemplate) = mutableUiState.update { state ->
        val draft = state.draft
        if (state.isSaving || draft == null) return@update state
        val list = state.saved.withDraft(draft.copy(template = template))
        val applied = if (draft.index == null) list.last() else list[draft.index]
        state.copy(draft = draft.copy(template = applied, isValid = editTemplates.isValid(list)), message = null)
    }

    fun closeDraft() = mutableUiState.update { it.copy(draft = null) }

    fun saveDraft() {
        val state = mutableUiState.value
        val draft = state.draft?.takeIf { state.canSaveDraft } ?: return
        if (draft.isOutdated(state.saved, canAdd = editTemplates.canAdd(state.saved))) {
            mutableUiState.update { it.copy(message = CHANGED_ELSEWHERE, isError = true) }
        } else {
            save(state.saved.withDraft(draft), closeDraft = true)
        }
    }

    /** Entfernen, Standard oder Verschieben: speichert sofort; Stellen ändern sich, also schließt eine offene Seite. */
    fun edit(edit: MessageTemplateEdit) {
        val state = mutableUiState.value
        if (state.isSaving || (edit is MessageTemplateEdit.MakeDefault && state.draft?.isDirty == true)) return
        val templates = editTemplates(state.saved, edit)
        if (templates != state.saved) save(templates, closeDraft = true)
    }

    private fun save(templates: List<MessageTemplate>, closeDraft: Boolean) {
        val current = user ?: return
        mutableUiState.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            saveTemplates(current, templates).fold(
                onSuccess = { saved ->
                    mutableUiState.update {
                        val done = it.copy(isSaving = false, message = "Gespeichert.", isError = false)
                        done.withSaved(saved).let { next -> if (closeDraft) next.copy(draft = null) else next }
                    }
                },
                onFailure = { error ->
                    mutableUiState.update {
                        val message = error.message ?: "Speichern fehlgeschlagen."
                        it.copy(isSaving = false, message = message, isError = true)
                    }
                },
            )
        }
    }

    private fun List<MessageTemplate>.withDraft(draft: TemplateDraft): List<MessageTemplate> = editTemplates(
        this,
        draft.index?.let { MessageTemplateEdit.Change(it, draft.template) } ?: MessageTemplateEdit.Add(draft.template),
    )

    private fun MessageTemplatesUiState.withSaved(saved: List<MessageTemplate>) = copy(
        saved = saved,
        canAddTemplate = editTemplates.canAdd(saved),
        canRemoveTemplate = editTemplates.canRemove(saved),
    )
}

// Another device may have changed the list meanwhile: never overwrite a different template or drop a new one.
private fun TemplateDraft.isOutdated(saved: List<MessageTemplate>, canAdd: Boolean): Boolean =
    index?.let { saved.getOrNull(it) != original } ?: !canAdd
