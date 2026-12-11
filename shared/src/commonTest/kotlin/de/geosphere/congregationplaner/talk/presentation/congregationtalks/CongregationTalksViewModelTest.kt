package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SetTalkPauseUseCase
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseEditor
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CongregationTalksViewModelTest {
    private val catalog = FakeTalkCatalogRepository(listOf(Talk(12, "A"), Talk(13, "B")))
    private val settings =
        FakeTalkPlanningSettingsRepository(TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1)))
    private val policy = TalkSchedulePermissionPolicy()
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private lateinit var viewModel: CongregationTalksViewModel

    private val state get() = viewModel.uiState.value

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = CongregationTalksViewModel(
            ObserveCongregationTalksUseCase(
                ObserveTalkCatalogUseCase(catalog),
                ObserveTalkPlanningSettingsUseCase(settings, policy),
            ),
            SetTalkPauseUseCase(settings, policy),
            policy,
        )
        viewModel.onCurrentUserChanged(planner)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `switching off stores a permanent pause and opens the page`() {
        assertTrue(state.canPlan)
        assertFalse(state.isLoading)
        assertEquals(listOf(null, null), state.rows.map { it.pause })

        viewModel.onSwitch(13, on = false)

        assertEquals(
            TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1), talkPauses = mapOf(13 to TalkPause())),
            settings.saved.last(),
        )
        assertEquals(listOf(null, TalkPause()), state.rows.map { it.pause })
        assertEquals(TalkPauseEditor(13, from = null, to = null), state.editor)
        assertNull(state.errorMessage)
    }

    @Test
    fun `saving the page stores the period`() {
        viewModel.onSwitch(13, on = false)
        val from = LocalDate(2027, 3, 1)
        val to = LocalDate(2027, 5, 31)

        viewModel.onPauseFromChange(from)
        viewModel.onPauseToChange(to)
        viewModel.onSavePause()

        assertEquals(mapOf(13 to TalkPause(from, to)), settings.saved.last().talkPauses)
        assertNull(state.editor)
    }

    @Test
    fun `a period ending before it starts cannot be saved`() {
        viewModel.onSwitch(13, on = false)
        val saves = settings.saved.size

        viewModel.onPauseFromChange(LocalDate(2027, 5, 31))
        viewModel.onPauseToChange(LocalDate(2027, 3, 1))
        viewModel.onSavePause()

        assertFalse(state.editor!!.isValid)
        assertEquals(saves, settings.saved.size)
        assertNotNull(state.editor)
    }

    @Test
    fun `a paused row opens the page with its period and closing keeps the pause`() {
        val pause = TalkPause(from = LocalDate(2027, 3, 1))
        settings.settings.value = TalkPlanningSettings(talkPauses = mapOf(13 to pause))

        viewModel.onOpenPause(13)
        assertEquals(TalkPauseEditor(13, from = pause.from, to = null), state.editor)

        viewModel.onClosePause()
        assertNull(state.editor)
        assertEquals(pause, state.rows.single { it.number == 13 }.pause)
    }

    @Test
    fun `switching on removes the pause`() {
        viewModel.onSwitch(13, on = false)

        viewModel.onSwitch(13, on = true)

        assertEquals(emptyMap(), settings.saved.last().talkPauses)
        assertNull(state.editor)
        assertEquals(listOf(null, null), state.rows.map { it.pause })
    }

    @Test
    fun `a failed save shows an error and keeps the row`() {
        settings.saveResult = Result.failure(IllegalStateException("denied"))

        viewModel.onSwitch(13, on = false)

        assertNotNull(state.errorMessage)
        assertNull(state.editor)
        assertEquals(listOf(null, null), state.rows.map { it.pause })
        viewModel.dismissError()
        assertNull(state.errorMessage)
    }

    @Test
    fun `the query narrows the rows`() {
        viewModel.onQueryChange("13")

        assertEquals("13", state.query)
        assertEquals(listOf(13), state.rows.map { it.number })
    }
}
