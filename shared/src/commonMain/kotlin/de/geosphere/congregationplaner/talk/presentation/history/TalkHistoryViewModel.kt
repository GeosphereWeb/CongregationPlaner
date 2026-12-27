package de.geosphere.congregationplaner.talk.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.history_load_error
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeakers
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkHistoryEntry
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.BuildTalkHistoryOverviewUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.FindPotentialSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.FrequencyGroup
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveSpeakerVisitsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkHistoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SearchSpeakerHistoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SpeakerHistory
import de.geosphere.congregationplaner.talk.domain.usecase.SpeakerVisitIndex
import de.geosphere.congregationplaner.talk.domain.usecase.TalkHistoryOverview
import de.geosphere.congregationplaner.talk.domain.usecase.TalkHistoryRow
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The history of the talks; the ViewModel derives [overview], [speakerResults] and [isSearching] via the use cases
 * from talk list, history and search text.
 */
data class TalkHistoryUiState(
    val talks: List<Talk> = emptyList(),
    val history: List<TalkHistoryEntry> = emptyList(),
    val isLoading: Boolean = true,
    val canView: Boolean = false,
    val selectedNumber: Int? = null,
    val query: String = "",
    val groupByFrequency: Boolean = false,
    /** Tile overview (heatmap) instead of the list (CP-191). */
    val showTiles: Boolean = false,
    val overview: TalkHistoryOverview = TalkHistoryOverview(),
    /** Result of the speaker search; empty while the search is not active. */
    val speakerResults: List<SpeakerHistory> = emptyList(),
    val isSearching: Boolean = false,
    override val errorMessage: UiText? = null,
    /** May contact speakers and create requests (talk planner). */
    val canPlan: Boolean = false,
    val externalSpeakers: List<ExternalSpeaker> = emptyList(),
    val members: List<Speaker> = emptyList(),
    val visits: SpeakerVisitIndex = SpeakerVisitIndex(),
    val speakerStatus: SpeakerLoadStatus = SpeakerLoadStatus.LOADING,
    /** The possible speakers of the selected talk (CP-213); empty without a selection. */
    val potentialSpeakers: PotentialSpeakers = PotentialSpeakers(),
) : ListDetailState {
    override val hasDetail: Boolean get() = selected != null

    /** The history is only displayed; it changes solely through the planning. */
    override val isSaving: Boolean get() = false

    val rows: List<TalkHistoryRow> get() = overview.rows
    val groups: List<FrequencyGroup> get() = overview.groups
    val neverHeldCount: Int get() = overview.neverHeldCount

    val selected: TalkHistoryRow? get() = rows.firstOrNull { it.talk.number == selectedNumber }

    /** The tiles are shown only without an active speaker search; the search always shows its result list. */
    val showsTiles: Boolean get() = showTiles && !isSearching

    /**
     * Statistics, hint and switch are in the header only without a search; while searching the list needs the space.
     */
    val showsHeaderExtras: Boolean get() = !isSearching
}

/** Overview of when which talk was given in the congregation (read-only). */
@Inject
class TalkHistoryViewModel(
    private val observeCatalog: ObserveCongregationTalksUseCase,
    private val observeHistory: ObserveTalkHistoryUseCase,
    private val policy: TalkSchedulePermissionPolicy,
    private val buildOverview: BuildTalkHistoryOverviewUseCase,
    private val searchSpeakers: SearchSpeakerHistoryUseCase,
    private val speakerUseCases: TalkHistorySpeakerUseCases,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(TalkHistoryUiState())
    val uiState = mutableUiState.asStateFlow()

    /** Changes the state and derives overview and search result again via the use cases. */
    private fun update(transform: (TalkHistoryUiState) -> TalkHistoryUiState) = mutableUiState.update { current ->
        val next = transform(current)
        next.copy(
            overview = buildOverview(next.talks, next.history),
            speakerResults = searchSpeakers(next.talks, next.history, next.query),
            isSearching = searchSpeakers.isActive(next.query),
            potentialSpeakers = next.selectedNumber?.let { number ->
                speakerUseCases.find(number, next.externalSpeakers, next.members, next.visits)
            } ?: PotentialSpeakers(),
        )
    }

    private var currentUser: AppUser? = null
    private var observeJob: Job? = null
    private val speakers = TalkHistorySpeakerLoader(viewModelScope, speakerUseCases, ::update)

    fun onCurrentUserChanged(user: AppUser) {
        currentUser = user
        val canView = policy.canViewTalkPlanning(user)
        update {
            it.copy(
                canView = canView,
                canPlan = policy.canPlanTalks(user),
                selectedNumber = it.selectedNumber.takeIf { canView },
            )
        }
        speakers.stop()
        if (canView) {
            observe(user)
            speakers.start(user)
        } else {
            observeJob?.cancel()
            observeJob = null
            update {
                it.copy(
                    talks = emptyList(),
                    history = emptyList(),
                    isLoading = false,
                    externalSpeakers = emptyList(),
                    members = emptyList(),
                    visits = SpeakerVisitIndex(),
                )
            }
        }
    }

    fun selectTalk(talk: Talk) {
        update { it.copy(selectedNumber = talk.number) }
    }

    /** Selects a talk by its number, e.g. when switching from the weekend planning. */
    fun selectTalkNumber(number: Int) {
        update { it.copy(selectedNumber = number) }
    }

    /** Searches speakers by name (from the second letter); the list changes immediately. */
    fun search(query: String) {
        update { it.copy(query = query) }
    }

    /** Toggles between the list by number and the view grouped by frequency. */
    fun setGroupByFrequency(enabled: Boolean) {
        update { it.copy(groupByFrequency = enabled) }
    }

    /** Toggles between list and tile overview; the selected talk stays selected. */
    fun setShowTiles(enabled: Boolean) {
        update { it.copy(showTiles = enabled) }
    }

    fun closeDetail() {
        update { it.copy(selectedNumber = null) }
    }

    /** Closes the error message; if it was a load error, loading is retried. */
    fun dismissError() {
        update { it.copy(errorMessage = null) }
        currentUser?.takeIf(policy::canViewTalkPlanning)?.let(::observe)
    }

    private fun observe(user: AppUser) {
        if (observeJob?.isActive == true) return
        update { it.copy(isLoading = true) }
        observeJob = viewModelScope.launch {
            combine(observeCatalog(user), observeHistory(user)) { talks, history -> talks to history }
                .catch { exception ->
                    val message = exception.messageOr(Res.string.history_load_error)
                    update { it.copy(isLoading = false, errorMessage = message) }
                }.collect { (talks, history) ->
                    update { it.copy(talks = talks, history = history, isLoading = false) }
                }
        }
    }
}

/** What "possible speakers" needs; bundled so that the ViewModel keeps a manageable signature. */
@Inject
class TalkHistorySpeakerUseCases(
    val externals: ObserveExternalSpeakersUseCase,
    val members: ObserveTalkMembersUseCase,
    val visits: ObserveSpeakerVisitsUseCase,
    val find: FindPotentialSpeakersUseCase,
    val userPolicy: UserPermissionPolicy,
)
