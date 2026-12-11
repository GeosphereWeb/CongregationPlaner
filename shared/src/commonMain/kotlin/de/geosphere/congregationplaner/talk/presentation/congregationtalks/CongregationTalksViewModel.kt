package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SetTalkPauseUseCase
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

/** Die Seite „Pause“ eines Vortrags: der Zeitraum, den der Planer gerade bearbeitet. */
data class TalkPauseEditor(val number: Int, val from: LocalDate?, val to: LocalDate?) {
    val title: String get() = "Pause für Nr. $number"
    val isValid: Boolean get() = TalkPause(from, to).isValid
}

/** Der Bereich „Vorträge“: die Landesliste mit dem Schalter je Vortrag für die eigene Versammlung. */
data class CongregationTalksUiState(
    val talks: List<Talk> = emptyList(),
    /** Heute; die Liste zeigt den Titel, der heute gilt. */
    val today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    val query: String = "",
    val isLoading: Boolean = true,
    val canPlan: Boolean = false,
    val errorMessage: String? = null,
    val editor: TalkPauseEditor? = null,
    /** Die Zeilen zu [talks], [today] und [query]; das ViewModel rechnet sie bei jeder Änderung neu. */
    val rows: List<CongregationTalkRow> = emptyList(),
)

/** Ändert den Zustand und rechnet die Zeilen zu Liste, Datum und Suche neu. */
private fun MutableStateFlow<CongregationTalksUiState>.updateWithRows(
    transform: (CongregationTalksUiState) -> CongregationTalksUiState,
) = update { current ->
    val next = transform(current)
    next.copy(rows = congregationTalkRows(next.talks, next.today, next.query))
}

/**
 * Vortragsplaner pausieren hier Vorträge für ihre Versammlung: Der Schalter speichert sofort, die Seite „Pause“ legt
 * optional den Zeitraum fest.
 */
@Inject
class CongregationTalksViewModel(
    private val observeTalks: ObserveCongregationTalksUseCase,
    private val setTalkPause: SetTalkPauseUseCase,
    private val policy: TalkSchedulePermissionPolicy,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CongregationTalksUiState())
    val uiState = mutableUiState.asStateFlow()

    private var currentUser: AppUser? = null
    private var observeJob: Job? = null

    fun onCurrentUserChanged(user: AppUser) {
        currentUser = user
        val canPlan = policy.canPlanTalks(user)
        observeJob?.cancel()
        mutableUiState.updateWithRows {
            it.copy(canPlan = canPlan, talks = emptyList(), isLoading = canPlan, editor = null)
        }
        if (!canPlan) return
        observeJob = viewModelScope.launch {
            observeTalks(user)
                .catch { exception ->
                    val message = exception.message ?: "Vortragsliste konnte nicht geladen werden."
                    mutableUiState.updateWithRows { it.copy(isLoading = false, errorMessage = message) }
                }.collect { talks ->
                    mutableUiState.updateWithRows { it.copy(talks = talks, isLoading = false) }
                }
        }
    }

    fun onQueryChange(query: String) {
        mutableUiState.updateWithRows { it.copy(query = query) }
    }

    /** Aus: eine Pause ohne Datum und die Seite dazu; ein: die Pause entfällt. Bei einem Fehler bleibt alles. */
    fun onSwitch(number: Int, on: Boolean) {
        save(number, if (on) null else TalkPause()) {
            mutableUiState.updateWithRows {
                it.copy(editor = if (on) null else TalkPauseEditor(number, from = null, to = null))
            }
        }
    }

    /** Öffnet die Seite einer pausierten Zeile mit ihrem Zeitraum. */
    fun onOpenPause(number: Int) {
        val pause = mutableUiState.value.talks.firstOrNull { it.number == number }?.congregationPause ?: return
        mutableUiState.updateWithRows { it.copy(editor = TalkPauseEditor(number, pause.from, pause.to)) }
    }

    fun onPauseFromChange(date: LocalDate?) {
        mutableUiState.updateWithRows { state -> state.copy(editor = state.editor?.copy(from = date)) }
    }

    fun onPauseToChange(date: LocalDate?) {
        mutableUiState.updateWithRows { state -> state.copy(editor = state.editor?.copy(to = date)) }
    }

    fun onSavePause() {
        val editor = mutableUiState.value.editor?.takeIf { it.isValid } ?: return
        save(editor.number, TalkPause(editor.from, editor.to)) {
            mutableUiState.updateWithRows { it.copy(editor = null) }
        }
    }

    /** Schließt die Seite; die bis dahin gespeicherte Pause bleibt. */
    fun onClosePause() {
        mutableUiState.updateWithRows { it.copy(editor = null) }
    }

    fun dismissError() {
        mutableUiState.updateWithRows { it.copy(errorMessage = null) }
    }

    /** Speichert die [pause]; [onSaved] läuft nur nach Erfolg, bei einem Fehler erscheint die Meldung. */
    private fun save(number: Int, pause: TalkPause?, onSaved: () -> Unit) {
        val user = currentUser ?: return
        viewModelScope.launch {
            setTalkPause(user, number, pause)
                .onSuccess { onSaved() }
                .onFailure { exception ->
                    val message = exception.message ?: "Die Pause konnte nicht gespeichert werden."
                    mutableUiState.updateWithRows { it.copy(errorMessage = message) }
                }
        }
    }
}
