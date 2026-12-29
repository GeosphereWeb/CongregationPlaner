package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.openRequestsOf
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.testing.FakeSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeferRequestUseCasesTest {
    private val policy = TalkSchedulePermissionPolicy()
    private val today = LocalDate(2026, 12, 28)
    private val later = today.plus(DatePeriod(days = 180))
    private val yesterday = today.minus(DatePeriod(days = 1))
    private val free = TalkSlot(LocalDate(2027, 1, 10), LocalTime(10, 0))
    private val taken = free.copy(
        talkNumber = 12,
        talkTitle = "Talk",
        speakerMemberId = "m1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
        requestId = "r1",
    )
    private val request = SpeakerRequest("r1", today.minus(DatePeriod(days = 60)))
    private val undated = request.copy(speakerMemberId = "m1", speakerLastName = "Muster")
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val direct = free.copy(speakerMemberId = "m1", speakerLastName = "Muster", speakerFirstName = "Max")
    private val helper = planner.copy(uid = "h", roles = setOf(CongregationRole.TALK_HELPER))

    private val schedule = FakeTalkScheduleRepository(listOf(taken))
    private val requests = FakeSpeakerRequestRepository(listOf(request), schedule)
    private val defer = DeferSpeakerRequestUseCase(requests, policy)

    private fun open(of: SpeakerRequest, slot: TalkSlot? = null) =
        OpenRequest(of, slot, needsFollowUp = false, datePassed = false)

    @Test
    fun `deferred request is only in the deferred filter`() {
        val deferred = open(undated.copy(deferredOn = today))

        assertTrue(deferred.isDeferred)
        assertEquals(listOf(RequestFilter.DEFERRED), RequestFilter.entries.filter { it.matches(deferred) })
        assertFalse(RequestFilter.DEFERRED.matches(open(undated)))
    }

    @Test
    fun `deferred request needs no follow up but stays due`() {
        val deferred = undated.copy(deferredOn = today, remindOn = today)

        val item = openRequestsOf(listOf(deferred), emptyList(), today).single()

        assertFalse(item.needsFollowUp)
        assertTrue(item.reminderDue)
    }

    @Test
    fun `defer with a day frees the slot and keeps speaker and talk`() = runBlocking {
        val saved = defer(planner, open(request, taken), later, " later ", today).getOrThrow()

        assertEquals(1, requests.writes.size)
        assertEquals(free, schedule.slots.value.single())
        assertEquals(saved, requests.requests.value.single())
        assertEquals("m1", saved.speakerMemberId)
        assertEquals("Muster", saved.speakerLastName)
        assertEquals(12, saved.talkNumber)
        assertEquals(today, saved.deferredOn)
        assertEquals(later, saved.remindOn)
        assertEquals("later", saved.note)
    }

    @Test
    fun `defer stores only a future reminder and a blank note as null`() = runBlocking {
        assertNull(defer(planner, open(undated), today, "  ", today).getOrThrow().remindOn)
        val saved = defer(planner, open(undated), yesterday, "  ", today).getOrThrow()

        assertNull(saved.remindOn)
        assertNull(saved.note)
    }

    @Test
    fun `defer rejects a note over 500 characters`() = runBlocking {
        val note = "x".repeat(SpeakerRequest.MAX_NOTE_LENGTH + 1)

        val result = defer(planner, open(undated), null, note, today)

        assertIs<TalkScheduleException.InvalidNote>(result.exceptionOrNull())
        assertTrue(requests.writes.isEmpty())
    }

    @Test
    fun `defer and resume need a planner`() = runBlocking {
        val deferred = defer(helper, open(undated), null, "", today)
        val resumed = ResumeSpeakerRequestUseCase(requests, policy)(helper, undated)

        assertIs<TalkScheduleException.NotAllowed>(deferred.exceptionOrNull())
        assertIs<TalkScheduleException.NotAllowed>(resumed.exceptionOrNull())
        assertTrue(requests.writes.isEmpty())
    }

    @Test
    fun `resume clears the deferral and the reminder`() = runBlocking {
        val deferred = undated.copy(deferredOn = today, remindOn = later)

        val saved = ResumeSpeakerRequestUseCase(requests, policy)(planner, deferred).getOrThrow()

        assertEquals(undated, saved)
        assertEquals(undated, requests.requests.value.single())
    }

    @Test
    fun `assigning a day ends the deferral and its reminder`() = runBlocking {
        val deferred = undated.copy(deferredOn = today, remindOn = later)
        val assign = AssignRequestToDateUseCase(requests, policy)

        assign(planner, deferred, free, emptyList()).getOrThrow()
        val dated = requests.requests.value.single()

        assertNull(dated.deferredOn)
        assertNull(dated.remindOn)
    }

    @Test
    fun `assigning a day keeps the reminder of a request that was not deferred`() = runBlocking {
        AssignRequestToDateUseCase(
            requests,
            policy,
        )(planner, undated.copy(remindOn = later), free, emptyList()).getOrThrow()

        assertEquals(later, requests.requests.value.single().remindOn)
    }

    @Test
    fun `entering a deferred speaker into a slot deletes the old request`() = runBlocking {
        schedule.slots.value = listOf(free)
        requests.requests.value = listOf(undated.copy(deferredOn = today), request.copy(id = "other"))

        SaveEditedSlotUseCase(
            requests,
            policy,
        )(planner, SlotEdit(free.date, free, direct, false), today, emptyList()).getOrThrow()

        assertEquals(listOf("other"), requests.requests.value.map { it.id })
    }

    @Test
    fun `an unchanged speaker or a past day keeps the deferred request`() = runBlocking {
        val deferred = undated.copy(deferredOn = today)
        requests.requests.value = listOf(deferred)
        val save = SaveEditedSlotUseCase(requests, policy)
        val past = free.copy(date = yesterday)

        save(planner, SlotEdit(free.date, direct, direct.copy(note = "n"), false), today, emptyList()).getOrThrow()
        save(planner, SlotEdit(past.date, past, direct.copy(date = past.date), false), today, emptyList()).getOrThrow()

        assertEquals(listOf(deferred), requests.requests.value)
    }

    @Test
    fun `saving a slot works when the requests cannot be read`() = runBlocking {
        requests.requests.value = listOf(undated.copy(deferredOn = today))
        requests.loadError = IllegalStateException("offline")

        val result =
            SaveEditedSlotUseCase(
                requests,
                policy,
            )(planner, SlotEdit(free.date, free, direct, false), today, emptyList())

        assertTrue(result.isSuccess)
        assertEquals(1, requests.requests.value.size)
    }
}
