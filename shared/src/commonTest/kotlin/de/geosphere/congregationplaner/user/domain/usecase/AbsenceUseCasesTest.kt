package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AbsenceException
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.permission.AbsencePolicy
import de.geosphere.congregationplaner.user.testing.FakeAbsenceRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AbsenceUseCasesTest {
    private val today = LocalDate(2027, 1, 10)
    private val from = LocalDate(2027, 1, 15)
    private val to = LocalDate(2027, 1, 20)
    private val day = LocalDate(2027, 1, 17)
    private val plain = AppUser(uid = "me", approved = true, congregation = testCongregation)
    private val planner = plain.copy(uid = "planner", roles = setOf(CongregationRole.TALK_PLANNER))
    private val helper = plain.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
    private val repository = FakeAbsenceRepository()
    private val schedule = FakeTalkScheduleRepository()
    private val add = AddAbsenceUseCase(repository, schedule, AbsencePolicy())

    private fun schedule(date: LocalDate, speaker: String? = null, chairman: String? = null) {
        schedule.slots.value += TalkSlot(date, LocalTime(10, 0), speakerMemberId = speaker, chairmanMemberId = chairman)
    }

    private suspend operator fun AddAbsenceUseCase.invoke(
        user: AppUser,
        memberId: String,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate,
        confirmed: Boolean = false,
    ) = invoke(user, Absence(memberId = memberId, from = from, to = to), today, confirmed)

    @Test
    fun scheduledMemberCannotAddOwnAbsence() = runTest {
        schedule(day, chairman = "me")

        val error = add(plain, "me", from, to, today, confirmed = true).exceptionOrNull()

        assertEquals(listOf(day), assertIs<AbsenceException.Assigned>(error).days)
        assertTrue(repository.absences.value.isEmpty())
    }

    @Test
    fun managerGetsWarningThenSaves() = runTest {
        schedule(day, speaker = "me")

        assertEquals(
            AddAbsenceOutcome.NeedsConfirmation(listOf(day)),
            add(planner, "me", from, to, today).getOrThrow(),
        )
        assertTrue(repository.absences.value.isEmpty())
        assertIs<AddAbsenceOutcome.Saved>(add(planner, "me", from, to, today, confirmed = true).getOrThrow())
        assertEquals("me", schedule.slots.value.single().speakerMemberId)
    }

    @Test
    fun managerGetsWarningForOwnAbsenceToo() = runTest {
        schedule(day, speaker = "planner")

        assertIs<AddAbsenceOutcome.NeedsConfirmation>(add(planner, "planner", from, to, today).getOrThrow())
    }

    @Test
    fun pastSlotDoesNotBlock() = runTest {
        schedule(LocalDate(2027, 1, 3), speaker = "me")

        val saved = add(plain, "me", LocalDate(2027, 1, 1), to, today).getOrThrow()

        assertEquals(
            Absence("absence-1", "me", LocalDate(2027, 1, 1), to),
            assertIs<AddAbsenceOutcome.Saved>(saved).absence,
        )
    }

    @Test
    fun loadFailureSavesNothing() = runTest {
        schedule.assignmentsError = IllegalStateException("offline")

        assertTrue(add(plain, "me", from, to, today).isFailure)
        assertTrue(repository.absences.value.isEmpty())
    }

    @Test
    fun helperCannotAddForOthers() = runTest {
        assertIs<AbsenceException.NotAllowed>(add(helper, "me", from, to, today).exceptionOrNull())
        assertIs<AbsenceException.NotAllowed>(
            add(plain.copy(approved = false), "me", from, to, today).exceptionOrNull(),
        )
    }

    @Test
    fun endBeforeStartOrInPastIsInvalid() = runTest {
        assertIs<AbsenceException.InvalidRange>(add(plain, "me", to, from, today).exceptionOrNull())
        assertIs<AbsenceException.InvalidRange>(
            add(plain, "me", LocalDate(2027, 1, 1), LocalDate(2027, 1, 9), today).exceptionOrNull(),
        )
    }

    @Test
    fun observeHidesPastEntries() = runTest {
        val past = Absence("p", "me", LocalDate(2027, 1, 1), LocalDate(2027, 1, 9))
        val later = Absence("l", "me", LocalDate(2027, 2, 1), LocalDate(2027, 2, 1))
        val soon = Absence("s", "me", today, today)
        repository.absences.value = listOf(later, past, soon)

        assertEquals(
            listOf(soon, later),
            ObserveAbsencesUseCase(repository, AbsencePolicy())(plain, "me", today).first(),
        )
    }

    @Test
    fun onlyTheOwnerOrAManagerDeletes() = runTest {
        val absence = Absence("a", "me", from, to)
        repository.absences.value = listOf(absence)
        val delete = DeleteAbsenceUseCase(repository, AbsencePolicy())

        assertIs<AbsenceException.NotAllowed>(delete(helper, absence).exceptionOrNull())
        delete(planner, absence).getOrThrow()
        assertTrue(repository.absences.value.isEmpty())
    }
}
