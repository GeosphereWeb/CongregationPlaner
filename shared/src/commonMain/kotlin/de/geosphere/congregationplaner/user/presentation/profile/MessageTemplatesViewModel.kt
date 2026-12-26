package de.geosphere.congregationplaner.user.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.save_failed
import congregationplaner.shared.generated.resources.saved
import congregationplaner.shared.generated.resources.templates_changed_elsewhere
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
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
 * The open page of a template: [index] is its position in the list (`null` for a new one), [original] the state at
 * opening, [template] the inputs. A new template can be saved right away, an existing one only once changed; [isDirty]
 * (for the confirmation on closing) applies only after an input.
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

    /** "Set as default" saves only the order; with open inputs they would be lost, so save first. */
    val canMakeDefault: Boolean get() = index != null && index > 0 && !isDirty
}

/**
 * The user's own WhatsApp templates: [saved] is the stored state, the first is the default. Every action saves
 * immediately; only a template's page ([draft]) collects inputs until "save". What is allowed is decided by
 * [EditMessageTemplatesUseCase].
 */
data class MessageTemplatesUiState(
    val saved: List<MessageTemplate> = emptyList(),
    val draft: TemplateDraft? = null,
    val canAddTemplate: Boolean = false,
    val canRemoveTemplate: Boolean = false,
    val isSaving: Boolean = false,
    val message: UiText? = null,
    val isError: Boolean = false,
) {
    val canSaveDraft: Boolean get() = draft?.canSave == true && !isSaving
    val canAdd: Boolean get() = canAddTemplate && !isSaving
    val canRemove: Boolean get() = canRemoveTemplate && !isSaving
}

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

    /** Takes over the stored state; an open page keeps its inputs. */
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
            mutableUiState.update { it.copy(message = UiText(Res.string.templates_changed_elsewhere), isError = true) }
        } else {
            save(state.saved.withDraft(draft), closeDraft = true)
        }
    }

    /** Remove, default or move: saves immediately; positions change, so an open page closes. */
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
                        val done = it.copy(isSaving = false, message = UiText(Res.string.saved), isError = false)
                        done.withSaved(saved).let { next -> if (closeDraft) next.copy(draft = null) else next }
                    }
                },
                onFailure = { error ->
                    mutableUiState.update {
                        val message = error.messageOr(Res.string.save_failed)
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
