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

/** Der Bereich „Vorträge“: die Landesliste mit dem Schalter je Vortrag für die eigene Versammlung. */
data class CongregationTalksUiState(
    val talks: List<Talk> = emptyList(),
    /** Heute; die Liste zeigt den Titel, der heute gilt. */
    val today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    val query: String = "",
    val isLoading: Boolean = true,
    val canPlan: Boolean = false,
    val errorMessage: String? = null,
) {
    val rows: List<CongregationTalkRow> get() = congregationTalkRows(talks, today, query)
}

/** Vortragsplaner schalten hier Vorträge für ihre Versammlung ab und wieder ein; jeder Schalter speichert sofort. */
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
        mutableUiState.update { it.copy(canPlan = canPlan, talks = emptyList(), isLoading = canPlan) }
        if (canPlan) observe(user)
    }

    fun onQueryChange(query: String) {
        mutableUiState.update { it.copy(query = query) }
    }

    /** Die Zeile folgt den gespeicherten Einstellungen; schlägt das Speichern fehl, bleibt sie, wie sie war. */
    fun onToggle(number: Int, disabled: Boolean) {
        val user = currentUser ?: return
        viewModelScope.launch {
            setTalkPause(user, number, if (disabled) TalkPause() else null).onFailure { exception ->
                val message = exception.message ?: "Vortrag konnte nicht umgeschaltet werden."
                mutableUiState.update { it.copy(errorMessage = message) }
            }
        }
    }

    fun dismissError() {
        mutableUiState.update { it.copy(errorMessage = null) }
    }

    private fun observe(user: AppUser) {
        observeJob = viewModelScope.launch {
            observeTalks(user)
                .catch { exception ->
                    val message = exception.message ?: "Vortragsliste konnte nicht geladen werden."
                    mutableUiState.update { it.copy(isLoading = false, errorMessage = message) }
                }.collect { talks ->
                    mutableUiState.update { it.copy(talks = talks, isLoading = false) }
                }
        }
    }
}
