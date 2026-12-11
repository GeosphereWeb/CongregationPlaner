package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SetTalkPauseUseCase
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
    fun `toggling saves through the use case and the row follows the stored settings`() {
        assertTrue(state.canPlan)
        assertFalse(state.isLoading)
        assertEquals(listOf(false, false), state.rows.map { it.disabled })

        viewModel.onToggle(13, disabled = true)

        assertEquals(
            TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1), talkPauses = mapOf(13 to TalkPause())),
            settings.saved.last(),
        )
        assertEquals(listOf(false, true), state.rows.map { it.disabled })
        assertNull(state.errorMessage)
    }

    @Test
    fun `a failed save shows an error and keeps the row`() {
        settings.saveResult = Result.failure(IllegalStateException("denied"))

        viewModel.onToggle(13, disabled = true)

        assertNotNull(state.errorMessage)
        assertEquals(listOf(false, false), state.rows.map { it.disabled })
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
