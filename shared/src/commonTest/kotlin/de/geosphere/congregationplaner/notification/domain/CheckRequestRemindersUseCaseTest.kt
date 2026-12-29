package de.geosphere.congregationplaner.notification.domain

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_kind_call
import congregationplaner.shared.generated.resources.contact_result_not_reached_inline
import congregationplaner.shared.generated.resources.reminder_last_attempt
import congregationplaner.shared.generated.resources.reminder_no_contact
import de.geosphere.congregationplaner.auth.testing.FakeAuthRepository
import de.geosphere.congregationplaner.auth.testing.FakeAuthUser
import de.geosphere.congregationplaner.notification.domain.usecase.CheckRequestRemindersUseCase
import de.geosphere.congregationplaner.notification.presentation.lines
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.domain.repository.CongregationSelectionStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.testing.FakeSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckRequestRemindersUseCaseTest {
    private val today = LocalDate(2026, 12, 17)
    private val burger = SpeakerRequest(
        id = "r1",
        createdOn = LocalDate(2026, 11, 29),
        contactAttempts = listOf(
            ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.NOT_REACHED),
        ),
        speakerMemberId = "m1",
        speakerLastName = "Burger",
        speakerFirstName = "Marc",
        remindOn = today,
    )
    private val huber = SpeakerRequest(
        id = "r2",
        createdOn = LocalDate(2026, 11, 20),
        speakerMemberId = "m2",
        speakerLastName = "Huber",
        speakerFirstName = "Stefan",
        remindOn = LocalDate(2026, 12, 10),
    )
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val auth = FakeAuthRepository(FakeAuthUser(uid = "p"))
    private val selection = Selection(SelectedCongregation(testCongregation, "Berlin"))
    private val users = FakeUserRepository(planner)
    private val requests = FakeSpeakerRequestRepository(listOf(burger))
    private val schedule = FakeTalkScheduleRepository()
    private val check = CheckRequestRemindersUseCase(
        auth,
        selection,
        users,
        requests,
        schedule,
        TalkSchedulePermissionPolicy(),
    )

    private fun at(date: LocalDate, hour: Int = 9) = LocalDateTime(date, LocalTime(hour, 0))

    @Test
    fun `planner gets due requests from 8 am once a day`() = runTest {
        val result = check(at(today), null).getOrThrow()
        assertEquals(listOf("r1"), result.due.map { it.request.id })
        assertTrue(result.remindNow)

        assertFalse(check(at(today, hour = 7), null).getOrThrow().remindNow)
        assertFalse(check(at(today), remindedOn = today).getOrThrow().remindNow)
        assertTrue(check(at(today), remindedOn = LocalDate(2026, 12, 16)).getOrThrow().remindNow)
    }

    @Test
    fun `a request settled on another device is not reminded from a stale cache`() = runTest {
        requests.serverRequests = emptyList()

        val result = check(at(today), null).getOrThrow()

        assertTrue(result.due.isEmpty())
        assertFalse(result.remindNow)
    }

    @Test
    fun `a request is reminded when its slot is missing in the local cache`() = runTest {
        requests.requests.value = listOf(
            burger.copy(speakerMemberId = null, speakerLastName = null, speakerFirstName = null),
        )
        schedule.serverSlots = listOf(TalkSlot(LocalDate(2027, 1, 10), LocalTime(10, 0), requestId = "r1"))

        assertEquals(listOf("r1"), check(at(today), null).getOrThrow().due.map { it.request.id })
    }

    @Test
    fun `a helper gets nothing`() = runTest {
        users.user.value = planner.copy(roles = setOf(CongregationRole.TALK_HELPER))

        val result = check(at(today), null).getOrThrow()

        assertTrue(result.due.isEmpty())
        assertFalse(result.remindNow)
    }

    @Test
    fun `requests not yet due are left out`() = runTest {
        requests.requests.value = listOf(burger.copy(remindOn = LocalDate(2026, 12, 18)), huber.copy(remindOn = null))

        assertTrue(check(at(today), null).getOrThrow().due.isEmpty())
    }

    @Test
    fun `a deferred request is reminded when due`() = runTest {
        requests.requests.value = listOf(burger.copy(deferredOn = LocalDate(2026, 12, 1)))

        assertEquals(listOf("r1"), check(at(today), null).getOrThrow().due.map { it.request.id })
    }

    @Test
    fun `no due requests cancels`() = runTest {
        // Accepted, declined or deleted: the request is gone, so nothing is due.
        requests.requests.value = emptyList()

        val result = check(at(today), null).getOrThrow()

        assertTrue(result.due.isEmpty())
        assertFalse(result.remindNow)
    }

    @Test
    fun `body lists last attempt per request`() = runTest {
        requests.requests.value = listOf(burger, huber)

        val result = check(at(today), null).getOrThrow()

        val attempt = listOf(
            "Burger, Marc",
            UiText(Res.string.contact_kind_call),
            "15.12.",
            UiText(Res.string.contact_result_not_reached_inline),
        )
        assertEquals(
            listOf(
                UiText(Res.string.reminder_no_contact, listOf("Huber, Stefan")),
                UiText(Res.string.reminder_last_attempt, attempt),
            ),
            result.lines(),
        )
    }

    private class Selection(var selection: SelectedCongregation?) : CongregationSelectionStore {
        override fun load(): SelectedCongregation? = selection

        override fun save(selection: SelectedCongregation) {
            this.selection = selection
        }

        override fun clear() {
            selection = null
        }
    }
}
