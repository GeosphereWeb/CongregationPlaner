package de.geosphere.congregationplaner.talk.presentation.reference

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.organization.domain.usecase.ListCountriesUseCase
import de.geosphere.congregationplaner.organization.presentation.country.CountryChoiceHolder
import de.geosphere.congregationplaner.organization.presentation.country.CountryChoiceState
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.followLatest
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
import kotlin.time.Clock

/**
 * Der gerade bearbeitete Vortrag. Die Nummer ist die Dokument-ID und nur bei einem neuen Vortrag änderbar;
 * [original] ist `null`, solange ein neuer Vortrag entsteht.
 */
data class TalkEditorState(
    val numberText: String,
    val original: Talk? = null,
    /** Die Titelvarianten mit Gültigkeit; anfangs die des [original] oder eine leere. */
    val versions: List<TalkVersion> = original?.versions ?: listOf(TalkVersion("")),
    /** Ob sich eine Variante hinzufügen oder entfernen lässt; entscheidet der [EditTalkVersionsUseCase]. */
    val canAddVersion: Boolean = false,
    val canRemoveVersion: Boolean = false,
    /** Warum die Varianten so nicht gespeichert werden können; `null` heißt gültig. */
    val problem: TalkVersionProblem? = null,
) {
    val isNew: Boolean get() = original == null

    /** Der Vortrag mit den bearbeiteten Varianten; die Pause des Landes bleibt die des [original]. */
    val talk: Talk? get() = numberText.toIntOrNull()?.let { Talk(it, versions, pause = original?.pause) }
    val isDirty: Boolean get() = isNew || talk != original
}

/** Der Hinweis im Editor, warum die Varianten so nicht gespeichert werden können. */
internal fun talkVersionProblemText(problem: TalkVersionProblem): String = when (problem) {
    TalkVersionProblem.NO_VERSIONS -> "Ein Vortrag braucht mindestens einen Titel."
    TalkVersionProblem.TOO_MANY -> "Höchstens ${Talk.MAX_VERSIONS} Titelvarianten."
    TalkVersionProblem.INVALID_TITLE ->
        "Jeder Titel braucht 1 bis ${TalkSlot.MAX_TALK_TITLE_LENGTH} Zeichen."
    TalkVersionProblem.END_BEFORE_START -> "„Gültig bis“ liegt vor „Gültig ab“."
    TalkVersionProblem.OVERLAP -> "Die Zeiträume der Titel überschneiden sich."
}

/** Ändert die Varianten des offenen Vortrags über den [EditTalkVersionsUseCase] (ADR-0025). */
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

    /** Der Editor mit den Angaben, die UseCase und Prüfung über ihn entscheiden. */
    fun withFlags(editor: TalkEditorState): TalkEditorState = editor.copy(
        canAddVersion = editVersions.canAdd(editor.versions),
        canRemoveVersion = editVersions.canRemove(editor.versions),
        problem = validateTalkVersions(editor.versions),
    )
}

data class TalkCatalogUiState(
    val talks: List<Talk> = emptyList(),
    /** Heute; die Liste zeigt den Titel, der heute gilt. */
    val today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    val isLoading: Boolean = true,
    val canManage: Boolean = false,
    /** Das Land, dessen Liste gepflegt wird. */
    val country: CountryChoiceState = CountryChoiceState(),
    val editor: TalkEditorState? = null,
    /** Die offene Seite „Pause“; unabhängig vom Editor. */
    val pauseEditor: TalkPauseEditor? = null,
    override val errorMessage: String? = null,
    override val isSaving: Boolean = false,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null
}

/** Die UseCases für die Eingaben im Vortrags-Editor. */
@Inject
class TalkInputUseCases(
    val cleanNumber: CleanTalkNumberInputUseCase,
    val checkNewNumber: CheckNewTalkNumberUseCase,
    val editVersions: EditTalkVersionsUseCase,
)

/** Die UseCases, die die Vortragsliste schreiben. */
@Inject
class TalkCatalogWrites(
    val saveTalk: SaveTalkUseCase,
    val deleteTalk: DeleteTalkUseCase,
    val setPause: SetCountryTalkPauseUseCase,
)

/** Pflege der Vortragsliste eines Landes durch globale Administratoren; das Land wird zuerst gewählt. */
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

    /** Die Nummer bereinigt der UseCase; bei einem vorhandenen Vortrag bleibt sie unverändert. */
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
            mutableUiState.update { it.copy(errorMessage = error?.message) }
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
                    mutableUiState.update { it.failed(exception, "Vortrag konnte nicht gespeichert werden.") }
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
                    mutableUiState.update { it.failed(exception, "Vortrag konnte nicht gelöscht werden.") }
                }
        }
    }

    /** Schließt die Fehlermeldung; war es ein Ladefehler, wird dabei erneut geladen. */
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
                    val message = exception.message ?: "Vortragsliste konnte nicht geladen werden."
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
        if (!allowed) mutableUiState.update { it.copy(errorMessage = MISSING_PERMISSION_MESSAGE) }
        return allowed
    }

    private companion object {
        const val MISSING_PERMISSION_MESSAGE = "Dafür fehlt dir die Berechtigung."
    }
}

private fun TalkCatalogUiState.failed(exception: Throwable, fallback: String) =
    copy(isSaving = false, errorMessage = exception.message ?: fallback)

/** Der neue Stand des offenen Vortrags, wenn der Editor ihm folgen soll (CP-218); sonst `null`. */
internal fun TalkEditorState.latestFrom(talks: List<Talk>, isSaving: Boolean): Talk? =
    followLatest(original, talks.find { it.number == original?.number }, isDirty || isSaving)
