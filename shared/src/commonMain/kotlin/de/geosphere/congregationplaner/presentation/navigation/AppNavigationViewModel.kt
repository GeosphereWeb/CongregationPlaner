package de.geosphere.congregationplaner.presentation.navigation

import androidx.lifecycle.ViewModel
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

/**
 * Der Navigationszustand der angemeldeten App. [congregationSection] und [globalSection] sind `null`, solange die
 * Übersicht des Hauptbereichs offen ist.
 */
data class AppNavigationUiState(
    val visible: VisibleNavigation = VisibleNavigation(),
    val destination: TopLevelDestination = TopLevelDestination.HOME,
    val congregationSection: CongregationSection? = null,
    val globalSection: GlobalSection? = null,
    /**
     * Der Vortrag, der in der Vortragshistorie vorausgewählt ist, solange man von der Planung dorthin gewechselt ist.
     */
    val historyTalkNumber: Int? = null,
    /** Der externe Redner, der in der Rednerliste geöffnet wird, solange man von der Planung dorthin gewechselt ist. */
    val directorySpeakerId: String? = null,
    /** Der Tag, zu dem die Planung am Wochenende springt, solange man von der Startseite dorthin gewechselt ist. */
    val scheduleDate: LocalDate? = null,
    /** Redner und Vortrag, mit denen „Anfragen“ den Dialog „Anfrage ohne Tag“ öffnet (aus der Vortragshistorie). */
    val requestTarget: RequestTarget? = null,
) {
    /** Zurück führt vom Unterbereich zur Übersicht und von dort zu Home; auf Home gibt es nichts mehr. */
    val canGoBack: Boolean get() = destination != TopLevelDestination.HOME
}

/** Hält die Auswahl und setzt sie auf Home bzw. die Übersicht zurück, wenn ein Bereich nicht mehr sichtbar ist. */
@Inject
class AppNavigationViewModel(private val access: NavigationAccess) : ViewModel() {
    private val mutableState = MutableStateFlow(AppNavigationUiState())
    val uiState = mutableState.asStateFlow()

    /** Berechnet die sichtbaren Bereiche neu, z. B. nach der Anmeldung oder einem Rollenwechsel. */
    fun onUserChanged(user: AppUser?) {
        if (user == null) {
            // Settings is always visible, so the filter below would keep it after signing out.
            mutableState.value = AppNavigationUiState()
            return
        }
        val visible = access.visibleFor(user)
        mutableState.update { state ->
            state.copy(
                visible = visible,
                destination = state.destination.takeIf { it in visible.topLevel } ?: TopLevelDestination.HOME,
                congregationSection = state.congregationSection?.takeIf { it in visible.congregationSections },
                globalSection = state.globalSection?.takeIf { it in visible.globalSections },
            )
        }
    }

    /** Öffnet einen Hauptbereich mit seiner Übersicht; nicht sichtbare Bereiche werden ignoriert. */
    fun select(destination: TopLevelDestination) {
        mutableState.update { state ->
            if (destination !in state.visible.topLevel) {
                state
            } else {
                state.copy(
                    destination = destination,
                    congregationSection = null,
                    globalSection = null,
                    historyTalkNumber = null,
                    directorySpeakerId = null,
                    scheduleDate = null,
                    requestTarget = null,
                )
            }
        }
    }

    /**
     * Ein Schritt zurück: Unterbereich → Übersicht → Home. Liefert `false`, wenn die App schon auf Home steht und das
     * System-Zurück greifen soll.
     */
    fun back(): Boolean {
        val state = mutableState.value
        return when {
            state.destination == TopLevelDestination.CONGREGATION && state.congregationSection != null ->
                true.also { openCongregationSection(null) }

            state.destination == TopLevelDestination.GLOBAL_ADMIN && state.globalSection != null ->
                true.also { openGlobalSection(null) }

            state.destination != TopLevelDestination.HOME -> true.also { select(TopLevelDestination.HOME) }

            else -> false
        }
    }

    fun openCongregationSection(section: CongregationSection?) {
        mutableState.update { state ->
            if (section != null && section !in state.visible.congregationSections) {
                state
            } else {
                state.copy(
                    destination = TopLevelDestination.CONGREGATION,
                    congregationSection = section,
                    historyTalkNumber = null,
                    directorySpeakerId = null,
                    scheduleDate = null,
                    requestTarget = null,
                )
            }
        }
    }

    /** Öffnet die Vortragshistorie mit dem Vortrag [number] vorausgewählt (aus der Planung am Wochenende). */
    fun openTalkHistory(number: Int) {
        mutableState.update { state ->
            if (CongregationSection.TALK_HISTORY !in state.visible.congregationSections) {
                state
            } else {
                state.copy(
                    destination = TopLevelDestination.CONGREGATION,
                    congregationSection = CongregationSection.TALK_HISTORY,
                    historyTalkNumber = number,
                    directorySpeakerId = null,
                    scheduleDate = null,
                    requestTarget = null,
                )
            }
        }
    }

    /** Öffnet die Rednerliste mit dem externen Redner [speakerId] (aus der Planung am Wochenende). */
    fun openExternalSpeaker(speakerId: String) {
        mutableState.update { state ->
            if (CongregationSection.EXTERNAL_SPEAKERS !in state.visible.congregationSections) {
                state
            } else {
                state.copy(
                    destination = TopLevelDestination.CONGREGATION,
                    congregationSection = CongregationSection.EXTERNAL_SPEAKERS,
                    historyTalkNumber = null,
                    directorySpeakerId = speakerId,
                    scheduleDate = null,
                    requestTarget = null,
                )
            }
        }
    }

    /** Öffnet die Planung am Wochenende beim Termin am [date] (aus „Besondere Ereignisse“ der Startseite). */
    fun openScheduleDate(date: LocalDate) {
        mutableState.update { state ->
            if (CongregationSection.WEEKEND_TALKS !in state.visible.congregationSections) {
                state
            } else {
                state.copy(
                    destination = TopLevelDestination.CONGREGATION,
                    congregationSection = CongregationSection.WEEKEND_TALKS,
                    historyTalkNumber = null,
                    directorySpeakerId = null,
                    scheduleDate = date,
                    requestTarget = null,
                )
            }
        }
    }

    /** Öffnet „Anfragen“ mit einer neuen Anfrage für [target] (aus „Mögliche Redner“ der Vortragshistorie). */
    fun openRequestDraft(target: RequestTarget) {
        mutableState.update { state ->
            if (CongregationSection.TALK_REQUESTS !in state.visible.congregationSections) {
                state
            } else {
                state.copy(
                    destination = TopLevelDestination.CONGREGATION,
                    congregationSection = CongregationSection.TALK_REQUESTS,
                    historyTalkNumber = null,
                    directorySpeakerId = null,
                    scheduleDate = null,
                    requestTarget = target,
                )
            }
        }
    }

    /** Das Ziel ist eingelöst; ein Neuaufbau der Anfragen (z. B. Dunkelmodus) öffnet den Dialog nicht noch einmal. */
    fun consumeRequestTarget() {
        mutableState.update { it.copy(requestTarget = null) }
    }

    fun openGlobalSection(section: GlobalSection?) {
        mutableState.update { state ->
            if (section != null && section !in state.visible.globalSections) {
                state
            } else {
                state.copy(
                    destination = TopLevelDestination.GLOBAL_ADMIN,
                    globalSection = section,
                    historyTalkNumber = null,
                    directorySpeakerId = null,
                    scheduleDate = null,
                    requestTarget = null,
                )
            }
        }
    }
}
