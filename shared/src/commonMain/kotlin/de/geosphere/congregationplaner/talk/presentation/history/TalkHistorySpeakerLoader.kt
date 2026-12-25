package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Whether the external speakers for "possible speakers" are loaded; otherwise an empty list would be misleading. */
enum class SpeakerLoadStatus { LOADING, LOADED, FAILED }

/**
 * Loads speakers and visits for "possible speakers" (CP-213). If they are missing (error, missing permission) the list
 * stays empty; the history itself stays usable. Everything is observed continuously because the first state may come
 * from an incomplete cache (CP-287).
 */
class TalkHistorySpeakerLoader(
    private val scope: CoroutineScope,
    private val useCases: TalkHistorySpeakerUseCases,
    private val update: ((TalkHistoryUiState) -> TalkHistoryUiState) -> Unit,
) {
    private val jobs = mutableListOf<Job>()

    fun start(user: AppUser) {
        update { it.copy(speakerStatus = SpeakerLoadStatus.LOADING) }
        jobs += scope.launch {
            useCases.externals(user)
                .catch { update { it.copy(speakerStatus = SpeakerLoadStatus.FAILED) } }
                .collect { speakers ->
                    update { it.copy(externalSpeakers = speakers, speakerStatus = SpeakerLoadStatus.LOADED) }
                }
        }
        keep(useCases.visits(user)) { state, visits -> state.copy(visits = visits) }
        if (useCases.userPolicy.canViewMembers(user)) {
            keep(useCases.members(user)) { state, members -> state.copy(members = members.speakers) }
        }
    }

    fun stop() {
        jobs.forEach(Job::cancel)
        jobs.clear()
    }

    private fun <T> keep(flow: Flow<T>, apply: (TalkHistoryUiState, T) -> TalkHistoryUiState) {
        jobs += scope.launch {
            flow.catch { }.collect { value -> update { apply(it, value) } }
        }
    }
}
