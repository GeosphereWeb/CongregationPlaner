package de.geosphere.congregationplaner.presentation.navigation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.section_congregation_talks_tab
import congregationplaner.shared.generated.resources.section_external_speakers_tab
import congregationplaner.shared.generated.resources.section_general_data
import congregationplaner.shared.generated.resources.section_import_export_tab
import congregationplaner.shared.generated.resources.section_talk_history
import congregationplaner.shared.generated.resources.section_talk_requests_tab
import congregationplaner.shared.generated.resources.section_weekend_talks_tab
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppNavigationViewModelTest {
    private val viewModel = AppNavigationViewModel(navigationAccess())

    private val planner = AppUser(uid = "p", approved = true, roles = setOf(CongregationRole.TALK_PLANNER))
    private val admin = AppUser(uid = "a", approved = true, roles = setOf(CongregationRole.CONGREGATION_ADMIN))

    private val state get() = viewModel.uiState.value

    @Test
    fun `starts at home without a user`() {
        assertEquals(TopLevelDestination.HOME, state.destination)
        assertEquals(VisibleNavigation(), state.visible)
    }

    @Test
    fun `selecting a visible area opens its overview`() {
        viewModel.onUserChanged(planner)

        viewModel.openCongregationSection(CongregationSection.TALK_HISTORY)
        viewModel.select(TopLevelDestination.CONGREGATION)

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertNull(state.congregationSection)
    }

    @Test
    fun `an area the user may not see cannot be selected`() {
        viewModel.onUserChanged(planner)

        viewModel.select(TopLevelDestination.GLOBAL_ADMIN)
        assertEquals(TopLevelDestination.HOME, state.destination)

        viewModel.openCongregationSection(CongregationSection.USER_MANAGEMENT)
        viewModel.openGlobalSection(GlobalSection.ORGANIZATION)
        assertEquals(TopLevelDestination.HOME, state.destination)
        assertNull(state.congregationSection)
        assertNull(state.globalSection)
    }

    @Test
    fun `opening a section selects its area`() {
        viewModel.onUserChanged(admin)

        viewModel.openCongregationSection(CongregationSection.USER_MANAGEMENT)

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertEquals(CongregationSection.USER_MANAGEMENT, state.congregationSection)

        viewModel.openCongregationSection(null)
        assertNull(state.congregationSection)
    }

    @Test
    fun `losing a role falls back to home`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)

        viewModel.onUserChanged(planner.copy(roles = emptySet()))

        assertEquals(TopLevelDestination.HOME, state.destination)
        assertNull(state.congregationSection)
    }

    @Test
    fun `losing only the open section keeps the area with its overview`() {
        val both = admin.copy(roles = setOf(CongregationRole.CONGREGATION_ADMIN, CongregationRole.TALK_PLANNER))
        viewModel.onUserChanged(both)
        viewModel.openCongregationSection(CongregationSection.TALK_HISTORY)

        viewModel.onUserChanged(admin)

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertNull(state.congregationSection)
    }

    @Test
    fun `signing out resets the navigation`() {
        viewModel.onUserChanged(admin)
        viewModel.openCongregationSection(CongregationSection.GENERAL_DATA)

        viewModel.onUserChanged(null)

        assertEquals(AppNavigationUiState(), state)
    }

    @Test
    fun `signing out from the settings also resets to home`() {
        viewModel.onUserChanged(admin)
        viewModel.select(TopLevelDestination.SETTINGS)

        viewModel.onUserChanged(null)

        assertEquals(AppNavigationUiState(), state)
    }

    @Test
    fun `a global admin opens global sections`() {
        viewModel.onUserChanged(AppUser(uid = "g", approved = true, isGlobalAdmin = true))

        viewModel.openGlobalSection(GlobalSection.TALK_REFERENCE)

        assertEquals(TopLevelDestination.GLOBAL_ADMIN, state.destination)
        assertEquals(GlobalSection.TALK_REFERENCE, state.globalSection)
    }

    @Test
    fun `back goes from the section to the overview and then home`() {
        viewModel.onUserChanged(admin)
        viewModel.openCongregationSection(CongregationSection.USER_MANAGEMENT)
        assertTrue(state.canGoBack)

        assertTrue(viewModel.back())
        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertNull(state.congregationSection)

        assertTrue(viewModel.back())
        assertEquals(TopLevelDestination.HOME, state.destination)
        assertFalse(state.canGoBack)
    }

    @Test
    fun `back on home is left to the system`() {
        viewModel.onUserChanged(admin)

        assertFalse(viewModel.back())
        assertEquals(TopLevelDestination.HOME, state.destination)
    }

    @Test
    fun `back works the same way in the global administration`() {
        viewModel.onUserChanged(AppUser(uid = "g", approved = true, isGlobalAdmin = true))
        viewModel.openGlobalSection(GlobalSection.ORGANIZATION)

        assertTrue(viewModel.back())
        assertEquals(TopLevelDestination.GLOBAL_ADMIN, state.destination)
        assertNull(state.globalSection)

        assertTrue(viewModel.back())
        assertEquals(TopLevelDestination.HOME, state.destination)
    }

    @Test
    fun `back from the overview of settings goes home`() {
        viewModel.onUserChanged(admin)
        viewModel.select(TopLevelDestination.SETTINGS)

        assertTrue(viewModel.back())
        assertEquals(TopLevelDestination.HOME, state.destination)
    }

    @Test
    fun `the talk planning sections are tabs of one area`() {
        assertEquals(
            listOf(
                Res.string.section_weekend_talks_tab,
                Res.string.section_talk_requests_tab,
                Res.string.section_congregation_talks_tab,
                Res.string.section_external_speakers_tab,
                Res.string.section_talk_history,
                Res.string.section_import_export_tab,
            ),
            CongregationSection.talkPlanning.map { it.tabLabel },
        )
        assertEquals(Res.string.section_general_data, CongregationSection.GENERAL_DATA.tabLabel)
    }

    @Test
    fun `opening a schedule date shows the weekend talks at that date`() {
        viewModel.onUserChanged(planner)
        viewModel.openTalkHistory(12)

        viewModel.openScheduleDate(LocalDate(2027, 1, 10))

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertEquals(CongregationSection.WEEKEND_TALKS, state.congregationSection)
        assertEquals(LocalDate(2027, 1, 10), state.scheduleDate)
        assertNull(state.historyTalkNumber)
    }

    @Test
    fun `opening a request jumps to the requests with that request`() {
        viewModel.onUserChanged(planner)

        viewModel.openRequest("r1")

        assertEquals(CongregationSection.TALK_REQUESTS, state.congregationSection)
        assertEquals("r1", state.focusRequestId)
    }

    @Test
    fun `the schedule date is dropped when another section is opened`() {
        viewModel.onUserChanged(planner)
        viewModel.openScheduleDate(LocalDate(2027, 1, 10))

        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)

        assertNull(state.scheduleDate)
    }

    @Test
    fun `opening the talk history preselects the talk`() {
        viewModel.onUserChanged(planner)

        viewModel.openTalkHistory(12)

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertEquals(CongregationSection.TALK_HISTORY, state.congregationSection)
        assertEquals(12, state.historyTalkNumber)
    }

    @Test
    fun `the preselected talk is dropped when another section is opened`() {
        viewModel.onUserChanged(planner)
        viewModel.openTalkHistory(12)

        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)

        assertNull(state.historyTalkNumber)
    }

    @Test
    fun `without the right to see the history nothing is opened`() {
        viewModel.onUserChanged(admin)

        viewModel.openTalkHistory(12)

        assertEquals(TopLevelDestination.HOME, state.destination)
        assertNull(state.historyTalkNumber)
    }

    @Test
    fun `opening an external speaker shows the speaker list with the speaker`() {
        viewModel.onUserChanged(planner)
        viewModel.openTalkHistory(12)

        viewModel.openExternalSpeaker("e1")

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertEquals(CongregationSection.EXTERNAL_SPEAKERS, state.congregationSection)
        assertEquals("e1", state.directorySpeakerId)
        assertNull(state.historyTalkNumber)
    }

    @Test
    fun `the opened speaker is dropped when another section is opened`() {
        viewModel.onUserChanged(planner)
        viewModel.openExternalSpeaker("e1")

        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)

        assertNull(state.directorySpeakerId)
    }

    @Test
    fun `without the right to see the speaker list nothing is opened`() {
        viewModel.onUserChanged(admin)

        viewModel.openExternalSpeaker("e1")

        assertEquals(TopLevelDestination.HOME, state.destination)
        assertNull(state.directorySpeakerId)
    }

    @Test
    fun `opening a request draft switches to the requests with the target`() {
        viewModel.onUserChanged(planner)
        viewModel.openTalkHistory(12)
        val target = RequestTarget(12, externalSpeakerId = "e1")

        viewModel.openRequestDraft(target)

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertEquals(CongregationSection.TALK_REQUESTS, state.congregationSection)
        assertEquals(target, state.requestTarget)
        assertNull(state.historyTalkNumber)
    }

    @Test
    fun `the request target is dropped on other navigation`() {
        viewModel.onUserChanged(planner)
        viewModel.openRequestDraft(RequestTarget(12, memberId = "m1"))

        viewModel.openTalkHistory(12)

        assertNull(state.requestTarget)
    }

    @Test
    fun `without the requests section a request draft opens nothing`() {
        viewModel.onUserChanged(admin)

        viewModel.openRequestDraft(RequestTarget(12, memberId = "m1"))

        assertNull(state.requestTarget)
        assertEquals(TopLevelDestination.HOME, state.destination)
    }

    @Test
    fun `a consumed request target is not opened again`() {
        viewModel.onUserChanged(planner)
        viewModel.openRequestDraft(RequestTarget(12, memberId = "m1"))

        viewModel.consumeRequestTarget()

        assertNull(state.requestTarget)
        assertEquals(CongregationSection.TALK_REQUESTS, state.congregationSection)
    }

    @Test
    fun `back after jumping from the schedule to the history returns to the schedule`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)
        viewModel.openTalkHistory(12)

        assertTrue(viewModel.back())

        assertEquals(CongregationSection.WEEKEND_TALKS, state.congregationSection)
        assertNull(state.historyTalkNumber)
    }

    @Test
    fun `back after jumping from the requests to the speaker list returns to the requests`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.TALK_REQUESTS)
        viewModel.openExternalSpeaker("s1")

        viewModel.back()

        assertEquals(CongregationSection.TALK_REQUESTS, state.congregationSection)
    }

    @Test
    fun `jumping to a section already on the stack drops the entries above it`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)
        viewModel.openTalkHistory(12)
        viewModel.openScheduleDate(LocalDate(2026, 12, 13))

        assertEquals(
            listOf(
                AppRoute.Home,
                AppRoute.Congregation(),
                AppRoute.Congregation(CongregationSection.WEEKEND_TALKS, scheduleDate = LocalDate(2026, 12, 13)),
            ),
            state.backStack,
        )
    }

    @Test
    fun `a jump from home goes back through the overview`() {
        viewModel.onUserChanged(planner)
        viewModel.openScheduleDate(LocalDate(2026, 12, 13))

        viewModel.back()

        assertEquals(TopLevelDestination.CONGREGATION, state.destination)
        assertNull(state.congregationSection)
    }

    @Test
    fun `switching talk planning tabs does not grow the stack`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)
        viewModel.openCongregationSection(CongregationSection.TALK_HISTORY)
        viewModel.openCongregationSection(CongregationSection.EXTERNAL_SPEAKERS)

        assertEquals(3, state.backStack.size)
        viewModel.back()
        assertNull(state.congregationSection)
    }

    @Test
    fun `losing a role cuts the stack before the first hidden entry`() {
        val both = admin.copy(roles = setOf(CongregationRole.CONGREGATION_ADMIN, CongregationRole.TALK_PLANNER))
        viewModel.onUserChanged(both)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)
        viewModel.openTalkHistory(12)

        viewModel.onUserChanged(admin)

        assertEquals(listOf(AppRoute.Home, AppRoute.Congregation()), state.backStack)
    }

    @Test
    fun `signing in again after a jump starts with only home on the stack`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)
        viewModel.openTalkHistory(12)

        viewModel.onUserChanged(null)
        viewModel.onUserChanged(planner)

        assertEquals(listOf(AppRoute.Home), state.backStack)
    }

    @Test
    fun `a jump through the requests back to the schedule keeps one entry per section`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.WEEKEND_TALKS)
        viewModel.openTalkHistory(12)
        viewModel.openRequestDraft(RequestTarget(12, memberId = "m1"))
        viewModel.openScheduleDate(LocalDate(2026, 12, 13))

        assertEquals(
            listOf(
                AppRoute.Home,
                AppRoute.Congregation(),
                AppRoute.Congregation(CongregationSection.WEEKEND_TALKS, scheduleDate = LocalDate(2026, 12, 13)),
            ),
            state.backStack,
        )
    }

    @Test
    fun `back from the requests clears the request target`() {
        viewModel.onUserChanged(planner)
        viewModel.openCongregationSection(CongregationSection.TALK_HISTORY)
        viewModel.openRequestDraft(RequestTarget(12, memberId = "m1"))

        viewModel.back()

        assertNull(state.requestTarget)
        assertEquals(CongregationSection.TALK_HISTORY, state.congregationSection)
    }

    @Test
    fun `a jump from the settings goes back through the overview`() {
        viewModel.onUserChanged(planner)
        viewModel.select(TopLevelDestination.SETTINGS)
        viewModel.openScheduleDate(LocalDate(2026, 12, 13))

        assertEquals(
            listOf(
                AppRoute.Home,
                AppRoute.Congregation(),
                AppRoute.Congregation(CongregationSection.WEEKEND_TALKS, scheduleDate = LocalDate(2026, 12, 13)),
            ),
            state.backStack,
        )
    }
}
