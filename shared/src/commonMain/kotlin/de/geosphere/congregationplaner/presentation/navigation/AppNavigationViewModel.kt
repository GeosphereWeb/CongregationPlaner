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
 * The navigation state of the signed-in app. [backStack] always starts with [AppRoute.Home]; the top entry is the
 * visible one. The other properties read from it.
 */
data class AppNavigationUiState(
    val visible: VisibleNavigation = VisibleNavigation(),
    val backStack: List<AppRoute> = listOf(AppRoute.Home),
    /** Speaker and talk with which "Anfragen" opens the dialog "request without day" (from the talk history). */
    val requestTarget: RequestTarget? = null,
) {
    private val top: AppRoute get() = backStack.last()
    private val congregationTop: AppRoute.Congregation? get() = top as? AppRoute.Congregation

    val destination: TopLevelDestination get() = top.destination

    /** `null` while the overview of "Versammlung" is open. */
    val congregationSection: CongregationSection? get() = congregationTop?.section

    /** `null` while the overview of "Globale Verwaltung" is open. */
    val globalSection: GlobalSection? get() = (top as? AppRoute.Global)?.section

    /** The talk preselected in the talk history (jump from the planning). */
    val historyTalkNumber: Int? get() = congregationTop?.historyTalkNumber

    /** The external speaker opened in the speaker list (jump from the planning). */
    val directorySpeakerId: String? get() = congregationTop?.directorySpeakerId

    /** The day the weekend planning jumps to (jump from the home page). */
    val scheduleDate: LocalDate? get() = congregationTop?.scheduleDate

    /** The request highlighted in "Anfragen" (jump from the planning). */
    val focusRequestId: String? get() = congregationTop?.focusRequestId

    /** Nothing lies below Home any more; system back applies there. */
    val canGoBack: Boolean get() = backStack.size > 1
}

/**
 * Holds the back stack. Normal opening resets it (Home, overview, area); jumps between areas push, so that back leads
 * to where one came from. Every area is at most once in the stack.
 */
@Inject
// One small open function per jump target keeps App.kt wiring and tests simple; splitting would only scatter them.
@Suppress("TooManyFunctions")
class AppNavigationViewModel(
    private val access: NavigationAccess,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AppNavigationUiState())
    val uiState = mutableState.asStateFlow()

    /** Recomputes the visible areas; the stack ends before the first entry that is no longer visible. */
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

    /** Opens a main area with its overview; invisible areas are ignored. */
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

    /** One step back. Returns `false` if the app is already on Home and system back should apply. */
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

    /** Opens the talk history with the talk [number] preselected (from the weekend planning). */
    fun openTalkHistory(number: Int) {
        val route = AppRoute.Congregation(CongregationSection.TALK_HISTORY, historyTalkNumber = number)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Opens the speaker list with the external speaker [speakerId] (from the weekend planning). */
    fun openExternalSpeaker(speakerId: String) {
        val route = AppRoute.Congregation(CongregationSection.EXTERNAL_SPEAKERS, directorySpeakerId = speakerId)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Opens the weekend planning at the slot on [date] (from "Besondere Ereignisse" of the home page). */
    fun openScheduleDate(date: LocalDate) {
        val route = AppRoute.Congregation(CongregationSection.WEEKEND_TALKS, scheduleDate = date)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Opens "Anfragen" at the request [requestId] (from a requested slot of the planning). */
    fun openRequest(requestId: String) {
        val route = AppRoute.Congregation(CongregationSection.TALK_REQUESTS, focusRequestId = requestId)
        mutableState.update { it.jumpedTo(route) }
    }

    /** Opens "Anfragen" with a new request for [target] (from "possible speakers" of the talk history). */
    fun openRequestDraft(target: RequestTarget) {
        mutableState.update { it.jumpedTo(AppRoute.Congregation(CongregationSection.TALK_REQUESTS), target) }
    }

    /** The target is redeemed; rebuilding the requests (e.g. dark mode) does not open the dialog again. */
    fun consumeRequestTarget() {
        mutableState.update { it.copy(requestTarget = null) }
    }
}

/** Normal opening: Home, overview and – if selected – the area; invisible targets change nothing. */
private fun AppNavigationUiState.opened(route: AppRoute, overview: AppRoute): AppNavigationUiState =
    if (!route.isVisibleIn(visible)) {
        this
    } else {
        copy(backStack = listOf(AppRoute.Home, overview, route).distinct(), requestTarget = null)
    }

/**
 * Jump: pushes [route]. If the area is already in the stack, it is cut from there on; if no entry of "Versammlung"
 * lies below (jump from the home page), back leads through its overview.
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

/** Whether [this] may be shown for the visibility [visible]; Home and settings always exist. */
private fun AppRoute.isVisibleIn(visible: VisibleNavigation): Boolean = when (this) {
    AppRoute.Home, AppRoute.Settings -> true
    is AppRoute.Congregation ->
        destination in visible.topLevel && (section == null || section in visible.congregationSections)
    is AppRoute.Global -> destination in visible.topLevel && (section == null || section in visible.globalSections)
}
