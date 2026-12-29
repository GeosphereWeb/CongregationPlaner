package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.testing.FakeSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RevertRequestStepUseCasesTest {
    private val policy = TalkSchedulePermissionPolicy()
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val helper = planner.copy(uid = "h", roles = setOf(CongregationRole.TALK_HELPER))
    private val missed = ContactAttempt(LocalDate(2026, 12, 14), ContactKind.CALL, ContactResult.NOT_REACHED)
    private val reached = ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.REACHED)
    private val slot = TalkSlot(
        LocalDate(2027, 1, 17),
        LocalTime(10, 0),
        talkNumber = 12,
        talkTitle = "Zwölf",
        speakerMemberId = "m1",
        speakerLastName = "Huber",
        speakerFirstName = "Stefan",
        speakerCongregation = "Holzkirchen",
        note = "Saal",
        requestId = "r1",
    )
    private val dated = SpeakerRequest(
        "r1",
        LocalDate(2026, 11, 20),
        note = "Frühjahr",
        contactAttempts = listOf(missed, reached),
        remindOn = LocalDate(2026, 12, 20),
    )
    private val schedule = FakeTalkScheduleRepository(listOf(slot))
    private val requests = FakeSpeakerRequestRepository(listOf(dated), schedule)

    @Test
    fun `reverting contacted removes the reached attempt and keeps the others`() = runBlocking {
        val reverted = RevertContactedUseCase(requests, policy)(planner, dated).getOrThrow()

        assertEquals(listOf(missed), reverted.contactAttempts)
        assertEquals(listOf(reverted), requests.requests.value)
    }

    @Test
    fun `restoring a request writes it back unchanged`() = runBlocking {
        RevertContactedUseCase(requests, policy)(planner, dated).getOrThrow()

        RestoreSpeakerRequestUseCase(requests, policy)(planner, dated).getOrThrow()

        assertEquals(listOf(dated), requests.requests.value)
    }

    @Test
    fun `releasing the day frees the slot and moves speaker and talk back into the request`() = runBlocking {
        val released = ReleaseRequestDateUseCase(requests, policy)(planner, OpenRequest(dated, slot, false, false))
            .getOrThrow()

        val freed = schedule.slots.value.single()
        assertNull(freed.requestId)
        assertNull(freed.speakerLastName)
        assertNull(freed.talkNumber)
        assertEquals("Saal", freed.note)
        assertEquals("m1", released.speakerMemberId)
        assertEquals("Huber", released.speakerLastName)
        assertEquals("Holzkirchen", released.speakerCongregation)
        assertEquals(12, released.talkNumber)
        assertEquals(dated.contactAttempts, released.contactAttempts)
        assertEquals(dated.remindOn, released.remindOn)
        assertEquals(listOf(released), requests.requests.value)
        assertEquals(1, requests.writes.size)
    }

    @Test
    fun `undo of releasing assigns the day again`() = runBlocking {
        val released = ReleaseRequestDateUseCase(requests, policy)(planner, OpenRequest(dated, slot, false, false))
            .getOrThrow()

        AssignRequestToDateUseCase(
            requests,
            policy,
        )(planner, released, schedule.slots.value.single(), emptyList()).getOrThrow()

        assertEquals("r1", schedule.slots.value.single().requestId)
        assertEquals("Huber", schedule.slots.value.single().speakerLastName)
    }

    @Test
    fun `releasing needs a day`() = runBlocking {
        val result = ReleaseRequestDateUseCase(requests, policy)(planner, OpenRequest(dated, null, false, false))

        assertIs<TalkScheduleException.InvalidRequest>(result.exceptionOrNull())
        assertTrue(requests.writes.isEmpty())
    }

    @Test
    fun `deleting one attempt keeps all others and the reminder`() = runBlocking {
        val updated = DeleteContactAttemptUseCase(requests, policy)(planner, dated, missed).getOrThrow()

        assertEquals(listOf(reached), updated.contactAttempts)
        assertEquals(dated.remindOn, updated.remindOn)
        assertEquals(listOf(updated), requests.requests.value)
    }

    @Test
    fun `deleting removes only one of two equal attempts`() = runBlocking {
        val twice = dated.copy(contactAttempts = listOf(missed, missed))

        val updated = DeleteContactAttemptUseCase(requests, policy)(planner, twice, missed).getOrThrow()

        assertEquals(listOf(missed), updated.contactAttempts)
    }

    @Test
    fun `only planners revert steps`() = runBlocking {
        val contacted = RevertContactedUseCase(requests, policy)(helper, dated)
        val released = ReleaseRequestDateUseCase(requests, policy)(helper, OpenRequest(dated, slot, false, false))
        val restored = RestoreSpeakerRequestUseCase(requests, policy)(helper, dated)
        val deleted = DeleteContactAttemptUseCase(requests, policy)(helper, dated, missed)

        assertIs<TalkScheduleException.NotAllowed>(contacted.exceptionOrNull())
        assertIs<TalkScheduleException.NotAllowed>(released.exceptionOrNull())
        assertIs<TalkScheduleException.NotAllowed>(restored.exceptionOrNull())
        assertIs<TalkScheduleException.NotAllowed>(deleted.exceptionOrNull())
        assertTrue(requests.writes.isEmpty())
    }
}
