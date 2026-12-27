package de.geosphere.congregationplaner.talk.presentation.history

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.BuildTalkHistoryOverviewUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.FindPotentialSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveSpeakerVisitsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkHistoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SearchSpeakerHistoryUseCase
import de.geosphere.congregationplaner.talk.testing.FakeExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TalkHistoryViewModelTest {
    private val planner = AppUser(
        uid = "planner",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN, CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
    private val member = AppUser(uid = "member", approved = true, congregation = testCongregation)

    private val first = Talk(1, "Erster Vortrag")
    private val second = Talk(2, "Zweiter Vortrag")
    private val spring = LocalDate(2026, 3, 1)
    private val autumn = LocalDate(2026, 10, 25)

    private lateinit var catalog: FakeTalkCatalogRepository
    private lateinit var schedule: FakeTalkScheduleRepository
    private lateinit var viewModel: TalkHistoryViewModel
    private lateinit var directory: FakeExternalSpeakerDirectoryRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        catalog = FakeTalkCatalogRepository(listOf(second, first))
        schedule = FakeTalkScheduleRepository(listOf(held(1, spring), held(1, autumn)))
        directory = FakeExternalSpeakerDirectoryRepository(
            listOf(ExternalCircuit("c1", "Nord")),
            listOf(ExternalCongregation("g1", "c1", "Altdorf")),
            listOf(VisitingSpeaker("e1", "g1", "Berg", "Lea", talkNumbers = listOf(1), ranking = 6)),
        )
        val ownSpeaker = AppUser(
            uid = "m1",
            approved = true,
            congregation = testCongregation,
            profile = MemberProfile(lastName = "Muster", firstName = "Max", isSpeaker = true, talkNumbers = listOf(1)),
        )
        val policy = TalkSchedulePermissionPolicy()
        viewModel = TalkHistoryViewModel(
            ObserveCongregationTalksUseCase(
                ObserveTalkCatalogUseCase(catalog),
                ObserveTalkPlanningSettingsUseCase(FakeTalkPlanningSettingsRepository(), policy),
            ),
            ObserveTalkHistoryUseCase(schedule),
            policy,
            BuildTalkHistoryOverviewUseCase(),
            SearchSpeakerHistoryUseCase(),
            TalkHistorySpeakerUseCases(
                ObserveExternalSpeakersUseCase(ObserveExternalDirectoryUseCase(directory)),
                ObserveTalkMembersUseCase(ObserveMembersUseCase(FakeUserRepository(members = listOf(ownSpeaker)))),
                ObserveSpeakerVisitsUseCase(schedule),
                FindPotentialSpeakersUseCase(),
                UserPermissionPolicy(),
            ),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.uiState.value

    private fun held(number: Int, day: LocalDate, lastName: String? = null, firstName: String? = null) = TalkSlot(
        date = day,
        time = LocalTime(10, 0),
        talkNumber = number,
        talkTitle = "Vortrag $number",
        speakerMemberId = lastName?.let { "m-$it" },
        speakerLastName = lastName,
        speakerFirstName = firstName,
    )

    @Test
    fun `planner sees every talk with its last held day or none`() {
        viewModel.onCurrentUserChanged(planner)

        assertTrue(state.canView)
        assertFalse(state.isLoading)
        assertEquals(listOf(first, second), state.rows.map { it.talk })
        assertEquals(autumn, state.rows[0].entry?.lastHeldOn)
        assertNull(state.rows[1].entry)
    }

    @Test
    fun `the list is sorted by number and grouping is off until switched on`() {
        val unsorted = BuildTalkHistoryOverviewUseCase()(listOf(Talk(3, "C"), Talk(1, "A"), Talk(2, "B")), emptyList())

        assertEquals(listOf(1, 2, 3), TalkHistoryUiState(overview = unsorted).rows.map { it.talk.number })
        assertFalse(state.groupByFrequency)

        viewModel.setGroupByFrequency(true)
        assertTrue(state.groupByFrequency)
        viewModel.setGroupByFrequency(false)
        assertFalse(state.groupByFrequency)
    }

    @Test
    fun `a talk helper sees the history`() {
        viewModel.onCurrentUserChanged(helper)
        viewModel.selectTalk(first)

        assertTrue(state.canView)
        assertEquals(2, state.rows.size)
        assertNotNull(state.selected)
    }

    @Test
    fun `dismissing an error keeps the helper's history`() {
        viewModel.onCurrentUserChanged(helper)
        viewModel.dismissError()

        assertEquals(2, state.rows.size)
    }

    @Test
    fun `other users do not load anything`() {
        viewModel.onCurrentUserChanged(member)
        viewModel.selectTalk(first)

        assertFalse(state.canView)
        assertTrue(state.rows.isEmpty())
        assertFalse(state.isLoading)
        assertNull(state.selected)
    }

    @Test
    fun `selecting a talk shows its days and closing the detail clears the selection`() {
        viewModel.onCurrentUserChanged(planner)
        assertFalse(state.hasDetail)

        viewModel.selectTalk(first)
        assertTrue(state.hasDetail)
        assertEquals(listOf(spring, autumn), state.selected?.entry?.heldOn)
        assertFalse(state.isSaving)

        viewModel.closeDetail()
        assertFalse(state.hasDetail)
        assertNull(state.selected)
    }

    @Test
    fun `the detail follows changes made by the planning`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectTalk(second)
        assertNull(state.selected?.entry)

        schedule.slots.value = schedule.slots.value + held(2, autumn)

        assertEquals(listOf(autumn), state.selected?.entry?.heldOn)
    }

    @Test
    fun `a load error is retried when dismissed`() {
        catalog.observeError = IllegalStateException("denied")
        viewModel.onCurrentUserChanged(planner)
        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertFalse(state.isLoading)

        catalog.observeError = null
        viewModel.dismissError()

        assertNull(state.errorMessage)
        assertEquals(2, state.rows.size)
    }

    @Test
    fun `a load error without a message falls back to a default text`() {
        catalog.observeError = IllegalStateException()

        viewModel.onCurrentUserChanged(planner)

        assertNotNull(state.errorMessage)
    }

    @Test
    fun `losing the permission clears the list and the selection`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectTalk(first)

        viewModel.onCurrentUserChanged(member)

        assertTrue(state.rows.isEmpty())
        assertNull(state.selected)
    }

    @Test
    fun `a talk can be selected by its number`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.selectTalkNumber(first.number)

        assertEquals(first, state.selected?.talk)
    }

    @Test
    fun `groups follow the frequency and the speaker search applies at once`() {
        schedule.slots.value = listOf(
            held(1, LocalDate(2025, 3, 2)),
            held(1, autumn, "Muster", "Max"),
            held(2, spring, "Berg", "Lea"),
        )
        viewModel.onCurrentUserChanged(planner)

        assertEquals(listOf(2, 1), viewModel.uiState.value.groups.map { it.count })
        assertFalse(viewModel.uiState.value.isSearching)

        viewModel.search("m")
        assertFalse(viewModel.uiState.value.isSearching)
        assertTrue(viewModel.uiState.value.speakerResults.isEmpty())

        viewModel.search("mus")
        assertTrue(viewModel.uiState.value.isSearching)
        assertEquals(listOf("Muster, Max"), viewModel.uiState.value.speakerResults.map { it.speaker })
        assertEquals(listOf(1), viewModel.uiState.value.speakerResults.single().talks.map { it.talkNumber })
    }

    @Test
    fun `switching to tiles keeps the selected talk`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectTalk(first)

        viewModel.setShowTiles(true)
        assertTrue(state.showTiles)
        assertEquals(first.number, state.selectedNumber)

        viewModel.setShowTiles(false)
        assertFalse(state.showTiles)
    }

    @Test
    fun `tiles give way to the speaker search`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.setShowTiles(true)
        assertTrue(state.showsTiles)

        viewModel.search("mu")
        assertFalse(state.showsTiles)
    }

    @Test
    fun `selecting a talk lists its potential speakers`() {
        viewModel.onCurrentUserChanged(planner)
        assertTrue(state.potentialSpeakers.isEmpty)

        viewModel.selectTalk(first)

        assertTrue(state.canPlan)
        assertEquals(listOf("Berg, Lea"), state.potentialSpeakers.external.map { it.name })
        assertEquals("Altdorf", state.potentialSpeakers.external.single().congregation)
        assertEquals(6, state.potentialSpeakers.external.single().ranking)
        assertEquals(listOf("Muster, Max"), state.potentialSpeakers.members.map { it.name })
    }

    @Test
    fun `a helper sees the potential speakers but may not plan`() {
        viewModel.onCurrentUserChanged(helper)
        viewModel.selectTalk(first)

        assertFalse(state.canPlan)
        assertEquals(1, state.potentialSpeakers.external.size)
    }

    @Test
    fun `failing speaker data leaves the history usable`() {
        directory.observeSpeakersError = IllegalStateException("offline")

        viewModel.onCurrentUserChanged(planner)
        viewModel.selectTalk(first)

        assertNull(state.errorMessage)
        assertTrue(state.potentialSpeakers.external.isEmpty())
        assertEquals(autumn, state.rows[0].entry?.lastHeldOn)
    }

    @Test
    fun `potential speakers follow the server after an incomplete first state`() {
        schedule.slots.value = emptyList()
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectTalk(first)

        directory.speakers.value = listOf(VisitingSpeaker("e2", "g1", "Neu", "Nina", talkNumbers = listOf(1)))
        schedule.slots.value = listOf(held(1, spring).copy(externalSpeakerId = "e2", speakerLastName = "Neu"))

        assertEquals(listOf("Neu, Nina"), state.potentialSpeakers.external.map { it.name })
        assertEquals(mapOf("e2" to SpeakerVisits(spring, 1)), state.visits.external)
    }

    @Test
    fun `the speaker status tells loading from failure`() {
        assertEquals(SpeakerLoadStatus.LOADING, state.speakerStatus)

        viewModel.onCurrentUserChanged(planner)
        assertEquals(SpeakerLoadStatus.LOADED, state.speakerStatus)

        directory.observeSpeakersError = IllegalStateException("offline")
        viewModel.onCurrentUserChanged(helper)
        assertEquals(SpeakerLoadStatus.FAILED, state.speakerStatus)
    }
}
