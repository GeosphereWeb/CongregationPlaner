package de.geosphere.congregationplaner.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.home_load_failed
import de.geosphere.congregationplaner.home.domain.model.HomeSummary
import de.geosphere.congregationplaner.home.domain.usecase.ObserveHomeSummaryUseCase
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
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

data class HomeUiState(val summary: HomeSummary = HomeSummary(), val errorMessage: UiText? = null)

/** Holds the data of the home page; the blocks follow from the roles of the signed-in user. */
@Inject
class HomeViewModel(private val observeSummary: ObserveHomeSummaryUseCase) : ViewModel() {
    private val mutableUiState = MutableStateFlow(HomeUiState())
    val uiState = mutableUiState.asStateFlow()

    private var observeJob: Job? = null
    private var observed: Pair<AppUser, LocalDate>? = null

    /**
     * Restarts the observation for [user], e.g. after sign-in or a role change; without a user everything is cleared.
     * shortcut: [today] is fixed from the start of the observation and does not roll over at midnight, restart every
     * few
     * hours if needed.
     */
    fun onCurrentUserChanged(user: AppUser?, today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())) {
        observeJob?.cancel()
        mutableUiState.value = HomeUiState()
        observed = user?.let { it to today }
        if (user == null) return
        observeJob = viewModelScope.launch {
            observeSummary(user, today)
                .catch { exception ->
                    val message = exception.messageOr(Res.string.home_load_failed)
                    mutableUiState.update { it.copy(errorMessage = message) }
                }.collect { summary -> mutableUiState.update { HomeUiState(summary) } }
        }
    }

    /** The home page is shown (again): after an error the observation restarts (CP-267). */
    fun onShown() {
        val (user, today) = observed ?: return
        if (uiState.value.errorMessage != null) onCurrentUserChanged(user, today)
    }
}
