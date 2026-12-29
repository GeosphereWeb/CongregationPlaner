package de.geosphere.congregationplaner.user.presentation.absence

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_error_connection
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.permission.AbsencePolicy
import de.geosphere.congregationplaner.user.domain.usecase.AddAbsenceUseCase
import de.geosphere.congregationplaner.user.domain.usecase.DeleteAbsenceUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveAbsencesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import de.geosphere.congregationplaner.user.testing.FakeAbsenceRepository
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.CompletableDeferred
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
class AbsenceViewModelTest {
    private val today = LocalDate(2027, 1, 10)
    private val day = LocalDate(2027, 1, 17)
    private val plain = AppUser(
        uid = "me",
        approved = true,
        congregation = testCongregation,
        profile = MemberProfile(lastName = "Muster"),
    )
    private val planner = plain.copy(uid = "planner", roles = setOf(CongregationRole.TALK_PLANNER))
    private val users = FakeUserRepository(members = listOf(plain, planner))
    private val absences = FakeAbsenceRepository()
    private val schedule = FakeTalkScheduleRepository()

    private fun viewModel(): AbsenceViewModel {
        val policy = AbsencePolicy()
        return AbsenceViewModel(
            ObserveAbsencesUseCase(absences, policy),
            AddAbsenceUseCase(absences, schedule, policy),
            DeleteAbsenceUseCase(absences, policy),
            ObserveMembersUseCase(users),
            policy,
        )
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun scheduled(memberId: String) {
        schedule.slots.value = listOf(TalkSlot(day, LocalTime(10, 0), speakerMemberId = memberId))
    }

    @Test
    fun savedAbsenceIsListedAndTheFormIsReset() {
        val viewModel = viewModel().apply { bind(plain, "me", today, withPersons = false) }

        viewModel.calendar.pickDay(day)
        viewModel.save()

        val state = viewModel.uiState.value
        assertEquals(listOf(day), state.absences.orEmpty().map { it.from })
        assertFalse(state.isAdding)
        assertFalse(state.isDirty)
    }

    @Test
    fun confirmationShowsDaysThenSaves() {
        scheduled("planner")
        val viewModel = viewModel().apply { bind(planner, "planner", today, withPersons = false) }
        viewModel.calendar.pickDay(day)

        viewModel.save()
        assertEquals(listOf(day), viewModel.uiState.value.confirmDays)
        assertTrue(absences.absences.value.isEmpty())
        viewModel.save(confirmed = true)

        assertNull(viewModel.uiState.value.confirmDays)
        assertEquals(1, absences.absences.value.size)
    }

    @Test
    fun assignedErrorListsDays() {
        scheduled("me")
        val viewModel = viewModel().apply { bind(plain, "me", today, withPersons = false) }
        viewModel.calendar.pickDay(day)

        viewModel.save()

        assertEquals(listOf(day), viewModel.uiState.value.blockedDays)
        assertNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun failuresAreShown() {
        schedule.assignmentsError = IllegalStateException("offline")
        val viewModel = viewModel().apply { bind(plain, "me", today, withPersons = false) }

        viewModel.calendar.pickDay(day)
        viewModel.save()

        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun managerCanSwitchPerson() {
        val viewModel = viewModel().apply { bind(planner, "planner", today, withPersons = true) }
        assertEquals(setOf("me", "planner"), viewModel.uiState.value.persons.map { it.id }.toSet())

        viewModel.selectPerson("me")
        viewModel.calendar.pickDay(day)
        viewModel.save()

        assertEquals("me", absences.absences.value.single().memberId)
        assertEquals("me", viewModel.uiState.value.memberId)
    }

    @Test
    fun aRunningSaveDoesNotReachTheNextMember() {
        scheduled("me")
        val gate = CompletableDeferred<Unit>()
        schedule.assignmentsGate = gate
        val viewModel = viewModel().apply { bind(planner, "me", today, withPersons = false) }
        viewModel.calendar.pickDay(day)
        viewModel.save()

        viewModel.bind(planner, "planner", today, withPersons = false)
        gate.complete(Unit)

        assertNull(viewModel.uiState.value.confirmDays)
        assertEquals("planner", viewModel.uiState.value.memberId)
        assertTrue(absences.absences.value.isEmpty())
    }

    @Test
    fun aFailedLoadIsNotAnEmptyList() {
        absences.observeError = IllegalStateException("Unable to resolve host")
        val viewModel = viewModel().apply { bind(plain, "me", today, withPersons = false) }

        assertNull(viewModel.uiState.value.absences)
        assertEquals(UiText(Res.string.absence_error_connection), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun offlineSavingAsksForTheConnection() {
        schedule.assignmentsError = IllegalStateException("Unable to resolve host")
        val viewModel = viewModel().apply { bind(plain, "me", today, withPersons = false) }

        viewModel.calendar.pickDay(day)
        viewModel.save()

        assertEquals(UiText(Res.string.absence_error_connection), viewModel.uiState.value.errorMessage)
    }

    private val later = LocalDate(2027, 2, 2)

    private fun opened() = viewModel().apply {
        bind(plain, "me", today, withPersons = false)
        calendar.open()
    }

    @Test
    fun oneDayIsSavedAsASingleDayAbsence() {
        val viewModel = opened()

        viewModel.calendar.pickDay(day)
        viewModel.save()

        val saved = absences.absences.value.single()
        assertEquals(day to day, saved.from to saved.to)
    }

    @Test
    fun twoTapsSpanARangeAcrossMonths() {
        val viewModel = opened()

        viewModel.calendar.pickDay(day)
        viewModel.calendar.showNextMonth()
        viewModel.calendar.pickDay(later)

        val state = viewModel.uiState.value
        assertEquals(day to later, state.start to state.end)
        assertTrue(LocalDate(2027, 1, 31) in state.selectedDays)
        assertEquals(17, state.selectedDays.size)
    }

    @Test
    fun anEarlierSecondTapStartsTheRange() {
        val viewModel = opened()

        viewModel.calendar.pickDay(day)
        viewModel.calendar.pickDay(LocalDate(2027, 1, 12))

        assertEquals(LocalDate(2027, 1, 12) to day, viewModel.uiState.value.run { start to end })
    }

    @Test
    fun aThirdTapStartsAgain() {
        val viewModel = opened()

        viewModel.calendar.pickDay(day)
        viewModel.calendar.pickDay(later)
        viewModel.calendar.pickDay(today)

        assertEquals(today to null, viewModel.uiState.value.run { start to end })
    }

    @Test
    fun pastDaysCannotBePickedAndThereIsNoEarlierMonth() {
        val viewModel = opened()

        viewModel.calendar.pickDay(LocalDate(2027, 1, 9))

        val state = viewModel.uiState.value
        assertNull(state.start)
        assertFalse(state.canGoBack)
        assertFalse(LocalDate(2027, 1, 9) in state.selectableDays)
        assertTrue(today in state.selectableDays)
    }

    @Test
    fun recordedDaysAreMarked() {
        absences.absences.value = listOf(Absence("a", "me", day, LocalDate(2027, 1, 19)))

        val viewModel = opened()

        assertEquals(setOf(day, LocalDate(2027, 1, 18), LocalDate(2027, 1, 19)), viewModel.uiState.value.markedDays)
    }

    @Test
    fun closingDropsTheSelection() {
        val viewModel = opened()
        viewModel.calendar.pickDay(day)

        viewModel.calendar.close()

        assertFalse(viewModel.uiState.value.isAdding)
        assertFalse(viewModel.uiState.value.isDirty)
    }

    @Test
    fun aNewDayMovesTodayAndKeepsTheSelection() {
        val viewModel = opened()
        viewModel.calendar.pickDay(day)

        viewModel.bind(plain, "me", LocalDate(2027, 1, 11), withPersons = false)

        assertEquals(LocalDate(2027, 1, 11), viewModel.uiState.value.today)
        assertEquals(day, viewModel.uiState.value.start)
    }

    @Test
    fun plainMemberGetsNoPersonSelection() {
        val viewModel = viewModel().apply { bind(plain, "me", today, withPersons = true) }

        assertTrue(viewModel.uiState.value.persons.isEmpty())
    }
}
