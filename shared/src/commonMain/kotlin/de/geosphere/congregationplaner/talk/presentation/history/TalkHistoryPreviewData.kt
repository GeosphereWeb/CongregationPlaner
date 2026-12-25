package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkHistoryEntry
import de.geosphere.congregationplaner.talk.domain.usecase.BuildTalkHistoryOverviewUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SearchSpeakerHistoryUseCase
import kotlinx.datetime.LocalDate

/** Preview state with the values the ViewModel otherwise derives via the use cases. */
@Suppress("LongParameterList")
internal fun previewState(
    talks: List<Talk>,
    history: List<TalkHistoryEntry>,
    isLoading: Boolean,
    canView: Boolean,
    selectedNumber: Int? = null,
    query: String = "",
    groupByFrequency: Boolean = false,
    showTiles: Boolean = false,
): TalkHistoryUiState {
    val search = SearchSpeakerHistoryUseCase()
    return TalkHistoryUiState(
        talks = talks,
        history = history,
        isLoading = isLoading,
        canView = canView,
        selectedNumber = selectedNumber,
        query = query,
        groupByFrequency = groupByFrequency,
        showTiles = showTiles,
        overview = BuildTalkHistoryOverviewUseCase()(talks, history),
        speakerResults = search(talks, history, query),
        isSearching = search.isActive(query),
    )
}

/** Fixed "today" of the previews so that the colours stay stable. */
internal val previewToday = LocalDate(2026, 11, 25)
