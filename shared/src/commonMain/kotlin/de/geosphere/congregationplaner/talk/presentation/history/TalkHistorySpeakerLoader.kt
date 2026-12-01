package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch

/** Ob die externen Redner für „Mögliche Redner“ geladen sind; sonst wäre eine leere Liste irreführend. */
enum class SpeakerLoadStatus { LOADING, LOADED, FAILED }

/**
 * Lädt Redner und Besuche für „Mögliche Redner“ (CP-213). Fehlen sie (Fehler, fehlendes Recht), bleibt die Liste leer;
 * die Historie selbst bleibt nutzbar. Alles wird einmal gelesen statt laufend beobachtet (Firestore-Kontingent,
 * CP-189); für Einladungsvorschläge reicht dieser Stand.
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
            useCases.externals(user).take(1)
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
            flow.take(1).catch { }.collect { value -> update { apply(it, value) } }
        }
    }
}
