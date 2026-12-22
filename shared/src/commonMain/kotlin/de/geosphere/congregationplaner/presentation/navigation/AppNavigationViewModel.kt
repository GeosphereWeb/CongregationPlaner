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
 * Der Navigationszustand der angemeldeten App. [backStack] beginnt immer mit [AppRoute.Home]; der oberste Eintrag ist
 * der sichtbare. Die übrigen Eigenschaften lesen ihn aus.
 */
data class AppNavigationUiState(
    val visible: VisibleNavigation = VisibleNavigation(),
    val backStack: List<AppRoute> = listOf(AppRoute.Home),
    /** Redner und Vortrag, mit denen „Anfragen“ den Dialog „Anfrage ohne Tag“ öffnet (aus der Vortragshistorie). */
    val requestTarget: RequestTarget? = null,
) {
    private val top: AppRoute get() = backStack.last()
    private val congregationTop: AppRoute.Congregation? get() = top as? AppRoute.Congregation

    val destination: TopLevelDestination get() = top.destination

    /** `null`, solange die Übersicht von „Versammlung“ offen ist. */
    val congregationSection: CongregationSection? get() = congregationTop?.section

    /** `null`, solange die Übersicht von „Globale Verwaltung“ offen ist. */
    val globalSection: GlobalSection? get() = (top as? AppRoute.Global)?.section

    /** Der Vortrag, der in der Vortragshistorie vorausgewählt ist (Sprung aus der Planung). */
    val historyTalkNumber: Int? get() = congregationTop?.historyTalkNumber

    /** Der externe Redner, der in der Rednerliste geöffnet wird (Sprung aus der Planung). */
    val directorySpeakerId: String? get() = congregationTop?.directorySpeakerId

    /** Der Tag, zu dem die Planung am Wochenende springt (Sprung von der Startseite). */
    val scheduleDate: LocalDate? get() = congregationTop?.scheduleDate

    /** Die Anfrage, die in „Anfragen“ hervorgehoben wird (Sprung aus der Planung). */
    val focusRequestId: String? get() = congregationTop?.focusRequestId

    /** Auf Home liegt nichts mehr darunter; dort greift das System-Zurück. */
    val canGoBack: Boolean get() = backStack.size > 1
}

/**
 * Hält den Backstack. Normales Öffnen setzt ihn zurück (Home, Übersicht, Bereich); Sprünge zwischen Bereichen legen
 * auf, damit Zurück dorthin führt, wo man herkam. Jeder Bereich steht höchstens einmal im Stapel.
 */
@Inject
// One small open function per jump target keeps App.kt wiring and tests simple; splitting would only scatter them.
@Suppress("TooManyFunctions")
class AppNavigationViewModel(
    private val access: NavigationAccess,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AppNavigationUiState())
    val uiState = mutableState.asStateFlow()

    /** Berechnet die sichtbaren Bereiche neu; der Stapel endet vor dem ersten Eintrag, der nicht mehr sichtbar ist. */
    fun onUserChanged(user: AppUser?) {
        if (user == null) {
            mutableState.value = AppNavigationUiState()
            return
        }
        val visible = access.visibleFor(user)
        mutableState.update { state ->
            state.copy(visible = visible, backStack = state.backStack.takeWhile { it.isVisibleIn(visible) })
        }
    }

    /** Öffnet einen Hauptbereich mit seiner Übersicht; nicht sichtbare Bereiche werden ignoriert. */
    fun select(destination: TopLevelDestination) {
        val overview = when (destination) {
            TopLevelDestination.HOME -> null
            TopLevelDestination.CONGREGATION -> AppRoute.Congregation()
            TopLevelDestination.GLOBAL_ADMIN -> AppRoute.Global()
            TopLevelDestination.SETTINGS -> AppRoute.Settings
        }
        mutableState.update { state ->
            if (destination !in state.visible.topLevel) {
                state
            } else {
                state.copy(backStack = listOfNotNull(AppRoute.Home, overview), requestTarget = null)
            }
        }
    }

    /** Ein Schritt zurück. Liefert `false`, wenn die App schon auf Home steht und das System-Zurück greifen soll. */
    fun back(): Boolean {
        val state = mutableState.value
        if (!state.canGoBack) return false
        mutableState.value = state.copy(backStack = state.backStack.dropLast(1), requestTarget = null)
        return true
    }

    fun openCongregationSection(section: CongregationSection?) {
        mutableState.update { it.opened(AppRoute.Congregation(section), AppRoute.Congregation()) }
    }

    fun openGlobalSection(section: GlobalSection?) {
        mutableState.update { it.opened(AppRoute.Global(section), AppRoute.Global()) }
    }

    /** Öffnet die Vortragshistorie mit dem Vortrag [number] vorausgewählt (aus der Planung am Wochenende). */
    fun openTalkHistory(number: Int) {
        val route = AppRoute.Congregation(CongregationSection.TALK_HISTORY, historyTalkNumber = number)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Öffnet die Rednerliste mit dem externen Redner [speakerId] (aus der Planung am Wochenende). */
    fun openExternalSpeaker(speakerId: String) {
        val route = AppRoute.Congregation(CongregationSection.EXTERNAL_SPEAKERS, directorySpeakerId = speakerId)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Öffnet die Planung am Wochenende beim Termin am [date] (aus „Besondere Ereignisse“ der Startseite). */
    fun openScheduleDate(date: LocalDate) {
        val route = AppRoute.Congregation(CongregationSection.WEEKEND_TALKS, scheduleDate = date)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Öffnet „Anfragen“ bei der Anfrage [requestId] (aus einem angefragten Termin der Planung). */
    fun openRequest(requestId: String) {
        val route = AppRoute.Congregation(CongregationSection.TALK_REQUESTS, focusRequestId = requestId)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Öffnet „Anfragen“ mit einer neuen Anfrage für [target] (aus „Mögliche Redner“ der Vortragshistorie). */
    fun openRequestDraft(target: RequestTarget) {
        mutableState.update { it.jumpedTo(AppRoute.Congregation(CongregationSection.TALK_REQUESTS), target) }
    }

    /** Das Ziel ist eingelöst; ein Neuaufbau der Anfragen (z. B. Dunkelmodus) öffnet den Dialog nicht noch einmal. */
    fun consumeRequestTarget() {
        mutableState.update { it.copy(requestTarget = null) }
    }
}

/** Normales Öffnen: Home, Übersicht und – falls gewählt – der Bereich; nicht sichtbare Ziele ändern nichts. */
private fun AppNavigationUiState.opened(route: AppRoute, overview: AppRoute): AppNavigationUiState =
    if (!route.isVisibleIn(visible)) {
        this
    } else {
        copy(backStack = listOf(AppRoute.Home, overview, route).distinct(), requestTarget = null)
    }

/**
 * Sprung: legt [route] auf. Steht der Bereich schon im Stapel, wird ab dort abgeschnitten; liegt kein Eintrag von
 * „Versammlung“ darunter (Sprung von der Startseite), führt Zurück über deren Übersicht.
 */
private fun AppNavigationUiState.jumpedTo(
    route: AppRoute.Congregation,
    target: RequestTarget? = null,
): AppNavigationUiState {
    if (!route.isVisibleIn(visible)) return this
    val existing = backStack.indexOfFirst { it is AppRoute.Congregation && it.section == route.section }
    val below = if (existing >= 0) backStack.take(existing) else backStack
    val base = below.takeIf { stack -> stack.any { it is AppRoute.Congregation } }
        ?: listOf(AppRoute.Home, AppRoute.Congregation())
    return copy(backStack = base + route, requestTarget = target)
}

/** Ob [this] für die Sichtbarkeit [visible] gezeigt werden darf; Home und Einstellungen gibt es immer. */
private fun AppRoute.isVisibleIn(visible: VisibleNavigation): Boolean = when (this) {
    AppRoute.Home, AppRoute.Settings -> true
    is AppRoute.Congregation ->
        destination in visible.topLevel && (section == null || section in visible.congregationSections)
    is AppRoute.Global -> destination in visible.topLevel && (section == null || section in visible.globalSections)
}
