package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_load_failed
import congregationplaner.shared.generated.resources.catalog_pause_failed
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SetTalkPauseUseCase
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

/** The "talks" area: the country list with the switch per talk for the own congregation. */
data class CongregationTalksUiState(
    val talks: List<Talk> = emptyList(),
    /** Today; the list shows the title that applies today. */
    val today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    val query: String = "",
    val isLoading: Boolean = true,
    val canPlan: Boolean = false,
    val errorMessage: UiText? = null,
    val editor: TalkPauseEditor? = null,
    /** The rows for [talks], [today] and [query]; the ViewModel recomputes them on every change. */
    val rows: List<CongregationTalkRow> = emptyList(),
)

/** Changes the state and recomputes the rows from list, date and search. */
private fun MutableStateFlow<CongregationTalksUiState>.updateWithRows(
    transform: (CongregationTalksUiState) -> CongregationTalksUiState,
) = update { current ->
    val next = transform(current)
    next.copy(rows = congregationTalkRows(next.talks, next.today, next.query))
}

/**
 * Talk planners pause talks for their congregation here: the switch saves immediately, the "pause" page optionally sets
 * the period.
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
                    val message = exception.messageOr(Res.string.catalog_load_failed)
                    mutableUiState.updateWithRows { it.copy(isLoading = false, errorMessage = message) }
                }.collect { talks ->
                    mutableUiState.updateWithRows { it.copy(talks = talks, isLoading = false) }
                }
        }
    }

    fun onQueryChange(query: String) {
        mutableUiState.updateWithRows { it.copy(query = query) }
    }

    /** Off: a pause without date and the page for it; on: the pause is removed. On an error everything stays. */
    fun onSwitch(number: Int, on: Boolean) {
        save(number, if (on) null else TalkPause()) {
            mutableUiState.updateWithRows {
                it.copy(editor = if (on) null else TalkPauseEditor(number, from = null, to = null))
            }
        }
    }

    /** Opens the page of a paused row with its period. */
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

    /** Closes the page; the pause saved so far stays. */
    fun onClosePause() {
        mutableUiState.updateWithRows { it.copy(editor = null) }
    }

    fun dismissError() {
        mutableUiState.updateWithRows { it.copy(errorMessage = null) }
    }

    /** Saves the [pause]; [onSaved] runs only after success, on an error the message appears. */
    private fun save(number: Int, pause: TalkPause?, onSaved: () -> Unit) {
        val user = currentUser ?: return
        viewModelScope.launch {
            setTalkPause(user, number, pause)
                .onSuccess { onSaved() }
                .onFailure { exception ->
                    val message = exception.messageOr(Res.string.catalog_pause_failed)
                    mutableUiState.updateWithRows { it.copy(errorMessage = message) }
                }
        }
    }
}
