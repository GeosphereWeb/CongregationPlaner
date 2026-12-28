package de.geosphere.congregationplaner.talk.presentation.reference

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_delete_talk_failed
import congregationplaner.shared.generated.resources.catalog_load_failed
import congregationplaner.shared.generated.resources.catalog_missing_permission
import congregationplaner.shared.generated.resources.catalog_problem_end_before_start
import congregationplaner.shared.generated.resources.catalog_problem_no_versions
import congregationplaner.shared.generated.resources.catalog_problem_overlap
import congregationplaner.shared.generated.resources.catalog_problem_title
import congregationplaner.shared.generated.resources.catalog_problem_too_many
import congregationplaner.shared.generated.resources.catalog_save_talk_failed
import de.geosphere.congregationplaner.organization.domain.usecase.ListCountriesUseCase
import de.geosphere.congregationplaner.organization.presentation.country.CountryChoiceHolder
import de.geosphere.congregationplaner.organization.presentation.country.CountryChoiceState
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.followLatest
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.TalkVersionProblem
import de.geosphere.congregationplaner.talk.domain.model.validateTalkVersions
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.CheckNewTalkNumberUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CleanTalkNumberInputUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.EditTalkVersionsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SetCountryTalkPauseUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.TalkVersionEdit
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseEditor
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock

/**
 * The talk being edited. The number is the document ID and can only be changed for a new talk; [original] is `null`
 * while a new talk is being created.
 */
data class TalkEditorState(
    val numberText: String,
    val original: Talk? = null,
    /** The title versions with validity; initially those of [original] or an empty one. */
    val versions: List<TalkVersion> = original?.versions ?: listOf(TalkVersion("")),
    /** Whether a version can be added or removed; decided by [EditTalkVersionsUseCase]. */
    val canAddVersion: Boolean = false,
    val canRemoveVersion: Boolean = false,
    /** Why the versions cannot be saved like this; `null` means valid. */
    val problem: TalkVersionProblem? = null,
) {
    val isNew: Boolean get() = original == null

    /** The talk with the edited versions; the pause of the country stays that of [original]. */
    val talk: Talk? get() = numberText.toIntOrNull()?.let { Talk(it, versions, pause = original?.pause) }
    val isDirty: Boolean get() = isNew || talk != original
}

/** The hint in the editor why the versions cannot be saved like this. */
internal fun talkVersionProblemText(problem: TalkVersionProblem): UiText = when (problem) {
    TalkVersionProblem.NO_VERSIONS -> UiText(Res.string.catalog_problem_no_versions)
    TalkVersionProblem.TOO_MANY -> UiText(Res.string.catalog_problem_too_many, listOf(Talk.MAX_VERSIONS))
    TalkVersionProblem.INVALID_TITLE ->
        UiText(Res.string.catalog_problem_title, listOf(TalkSlot.MAX_TALK_TITLE_LENGTH))
    TalkVersionProblem.END_BEFORE_START -> UiText(Res.string.catalog_problem_end_before_start)
    TalkVersionProblem.OVERLAP -> UiText(Res.string.catalog_problem_overlap)
}

/** Changes the versions of the open talk via [EditTalkVersionsUseCase] (ADR-0025). */
class TalkVersionsHolder(
    private val state: MutableStateFlow<TalkCatalogUiState>,
    private val editVersions: EditTalkVersionsUseCase,
) {
    fun edit(edit: TalkVersionEdit) = state.update { current ->
        val editor = current.editor
        if (current.isSaving || editor == null) {
            current
        } else {
            current.copy(editor = withFlags(editor.copy(versions = editVersions(editor.versions, edit))))
        }
    }

    /** The editor with the information that use case and check decide about it. */
    fun withFlags(editor: TalkEditorState): TalkEditorState = editor.copy(
        canAddVersion = editVersions.canAdd(editor.versions),
        canRemoveVersion = editVersions.canRemove(editor.versions),
        problem = validateTalkVersions(editor.versions),
    )
}

data class TalkCatalogUiState(
    val talks: List<Talk> = emptyList(),
    /** Today; the list shows the title that applies today. */
    val today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    val isLoading: Boolean = true,
    val canManage: Boolean = false,
    /** The country whose list is maintained. */
    val country: CountryChoiceState = CountryChoiceState(),
    val editor: TalkEditorState? = null,
    /** The open "pause" page; independent of the editor. */
    val pauseEditor: TalkPauseEditor? = null,
    override val errorMessage: UiText? = null,
    override val isSaving: Boolean = false,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null
}

/** The use cases for the inputs in the talk editor. */
@Inject
class TalkInputUseCases(
    val cleanNumber: CleanTalkNumberInputUseCase,
    val checkNewNumber: CheckNewTalkNumberUseCase,
    val editVersions: EditTalkVersionsUseCase,
)

/** The use cases that write the talk list. */
@Inject
class TalkCatalogWrites(
    val saveTalk: SaveTalkUseCase,
    val deleteTalk: DeleteTalkUseCase,
    val setPause: SetCountryTalkPauseUseCase,
)

/** Maintenance of a country's talk list by global administrators; the country is chosen first. */
@Inject
class TalkCatalogManagementViewModel(
    private val observeCatalog: ObserveTalkCatalogUseCase,
    private val writes: TalkCatalogWrites,
    private val policy: TalkReferenceDataPolicy,
    private val input: TalkInputUseCases,
    listCountries: ListCountriesUseCase,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(TalkCatalogUiState())
    val uiState = mutableUiState.asStateFlow()

    val versions = TalkVersionsHolder(mutableUiState, input.editVersions)

    val countries = CountryChoiceHolder(
        viewModelScope,
        listCountries,
        read = { mutableUiState.value.country },
        write = { country -> mutableUiState.update { it.copy(country = country) } },
        // Another country: load its list; an open editor belonged to the old country.
        onSelected = { country ->
            observeJob?.cancel()
            observeJob = null
            mutableUiState.update {
                it.copy(talks = emptyList(), editor = null, pauseEditor = null, isLoading = country != null)
            }
            observe()
        },
    )

    private var currentUser: AppUser? = null
    private var observeJob: Job? = null

    val pause = CountryTalkPauseHolder(
        mutableUiState,
        viewModelScope,
        writes.setPause,
        user = { currentUser?.takeIf { checkAllowed() } },
        country = { mutableUiState.value.country.selected },
    )

    fun onCurrentUserChanged(user: AppUser) {
        currentUser = user
        val canManage = policy.canManage(user)
        mutableUiState.update {
            it.copy(
                canManage = canManage,
                editor = it.editor?.takeIf { canManage },
                pauseEditor = it.pauseEditor?.takeIf { canManage },
            )
        }
        if (canManage) {
            countries.load(user.congregation)
            observe()
        } else {
            observeJob?.cancel()
            observeJob = null
            mutableUiState.update { it.copy(talks = emptyList(), isLoading = false) }
        }
    }

    fun newTalk() {
        val state = mutableUiState.value
        if (state.isSaving || !checkAllowed() || state.country.selected == null) return
        val editor = versions.withFlags(TalkEditorState(""))
        mutableUiState.update { it.copy(editor = editor, errorMessage = null) }
    }

    fun editTalk(talk: Talk) {
        if (mutableUiState.value.isSaving || !checkAllowed()) return
        val editor = versions.withFlags(TalkEditorState(talk.number.toString(), talk))
        mutableUiState.update { it.copy(editor = editor, errorMessage = null) }
    }

    /** The use case cleans up the number; for an existing talk it stays unchanged. */
    fun updateEditor(editor: TalkEditorState) {
        mutableUiState.update { state ->
            if (state.isSaving) return@update state
            val number = if (editor.isNew) input.cleanNumber(editor.numberText) else null
            val next = editor.copy(numberText = number ?: editor.original?.number.toString())
            state.copy(editor = versions.withFlags(next))
        }
    }

    fun cancelEditing() {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(editor = null, errorMessage = null) }
    }

    fun save() {
        val state = mutableUiState.value
        val editor = state.editor ?: return
        if (state.isSaving || !checkAllowed()) return
        val user = currentUser ?: return
        val country = state.country.selected ?: return
        val talk = editor.talk
        val error = if (editor.isNew || talk == null) input.checkNewNumber(talk?.number, state.talks) else null
        if (talk == null || error != null) {
            mutableUiState.update { it.copy(errorMessage = error?.uiText()) }
            return
        }
        mutableUiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            writes.saveTalk(user, country, talk)
                .onSuccess { saved ->
                    val next = versions.withFlags(TalkEditorState(saved.number.toString(), saved))
                    // Show the result at once; the snapshot flow can lag behind, especially on desktop.
                    mutableUiState.update {
                        val talks = (it.talks.filterNot { t -> t.number == saved.number } + saved)
                            .sortedBy { t -> t.number }
                        it.copy(talks = talks, editor = next, isSaving = false)
                    }
                }.onFailure { exception ->
                    mutableUiState.update { it.failed(exception, Res.string.catalog_save_talk_failed) }
                }
        }
    }

    fun delete(talk: Talk) {
        if (mutableUiState.value.isSaving || !checkAllowed()) return
        val user = currentUser ?: return
        val country = mutableUiState.value.country.selected ?: return
        mutableUiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            writes.deleteTalk(user, country, talk.number)
                .onSuccess {
                    mutableUiState.update { state ->
                        state.copy(
                            talks = state.talks.filterNot { it.number == talk.number },
                            editor = state.editor?.takeUnless { it.original?.number == talk.number },
                            isSaving = false,
                        )
                    }
                }.onFailure { exception ->
                    mutableUiState.update { it.failed(exception, Res.string.catalog_delete_talk_failed) }
                }
        }
    }

    /** Closes the error message; if it was a load error, loading is retried. */
    fun dismissError() {
        mutableUiState.update { it.copy(errorMessage = null) }
        if (currentUser?.let(policy::canManage) == true) observe()
    }

    private fun observe() {
        if (observeJob?.isActive == true) return
        val country = mutableUiState.value.country.selected ?: return
        mutableUiState.update { it.copy(isLoading = true) }
        observeJob = viewModelScope.launch {
            observeCatalog(country)
                .catch { exception ->
                    val message = exception.catalogMessage(Res.string.catalog_load_failed)
                    mutableUiState.update { it.copy(isLoading = false, errorMessage = message) }
                }.collect { talks ->
                    mutableUiState.update { state ->
                        val editor = state.editor?.let { e ->
                            e.latestFrom(talks, state.isSaving)
                                ?.let { t -> versions.withFlags(TalkEditorState(t.number.toString(), t)) }
                                ?: e
                        }
                        state.copy(talks = talks, isLoading = false, editor = editor)
                    }
                }
        }
    }

    private fun checkAllowed(): Boolean {
        val allowed = currentUser?.let(policy::canManage) == true
        if (!allowed) mutableUiState.update { it.copy(errorMessage = UiText(Res.string.catalog_missing_permission)) }
        return allowed
    }
}

private fun TalkCatalogUiState.failed(exception: Throwable, fallback: StringResource) =
    copy(isSaving = false, errorMessage = exception.catalogMessage(fallback))

/** The new state of the open talk if the editor should follow it (CP-218); otherwise `null`. */
internal fun TalkEditorState.latestFrom(talks: List<Talk>, isSaving: Boolean): Talk? =
    followLatest(original, talks.find { it.number == original?.number }, isDirty || isSaving)
