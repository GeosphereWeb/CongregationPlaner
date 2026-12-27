package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_error_save
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.openStep
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.AcceptSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.AddContactAttemptUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.AssignRequestToDateUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeclineSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteContactAttemptUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveOpenRequestsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ReleaseRequestDateUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.RestoreSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.RevertContactedUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.UndoAcceptSpeakerRequestUseCase
import de.geosphere.congregationplaner.talk.testing.FakeExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.testing.FakeSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class SpeakerRequestsViewModelTest {
    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val helper = planner.copy(uid = "h", roles = setOf(CongregationRole.TALK_HELPER))

    private val requestedSlot = TalkSlot(
        today.plus(DatePeriod(days = 14)),
        LocalTime(10, 0),
        speakerLastName = "Gast",
        speakerFirstName = "",
        requestId = "r1",
    )
    private val freeSlot = TalkSlot(today.plus(DatePeriod(days = 21)), LocalTime(10, 0))
    private val dated = SpeakerRequest("r1", today)
    private val undated = SpeakerRequest("u1", today, speakerLastName = "Huber", speakerFirstName = "")

    private lateinit var schedule: FakeTalkScheduleRepository
    private lateinit var requests: FakeSpeakerRequestRepository
    private lateinit var catalog: FakeTalkCatalogRepository
    private lateinit var viewModel: SpeakerRequestsViewModel

    private val state get() = viewModel.uiState.value

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        schedule = FakeTalkScheduleRepository(listOf(requestedSlot, freeSlot))
        requests = FakeSpeakerRequestRepository(listOf(dated, undated), schedule)
        catalog = FakeTalkCatalogRepository(listOf(Talk(12, "Zwölf")))
        val policy = TalkSchedulePermissionPolicy()
        val externals = FakeExternalSpeakerDirectoryRepository(
            listOf(ExternalCircuit("c1", "Kreis Nord")),
            listOf(ExternalCongregation("g1", "c1", "Nord")),
            listOf(VisitingSpeaker("e1", "g1", "Extern", "Eva")),
        )
        viewModel = SpeakerRequestsViewModel(
            ObserveOpenRequestsUseCase(requests, schedule, policy),
            SpeakerRequestChangeUseCases(
                SaveSpeakerRequestUseCase(requests, policy),
                AddContactAttemptUseCase(requests, policy),
                AcceptSpeakerRequestUseCase(requests, policy),
                DeclineSpeakerRequestUseCase(requests, policy),
                AssignRequestToDateUseCase(requests, policy),
            ),
            RequestStepUseCases(
                UndoAcceptSpeakerRequestUseCase(requests, policy),
                RevertContactedUseCase(requests, policy),
                RestoreSpeakerRequestUseCase(requests, policy),
                ReleaseRequestDateUseCase(requests, policy),
                DeleteContactAttemptUseCase(requests, policy),
            ),
            RequestReferenceUseCases(
                ObserveTalkMembersUseCase(ObserveMembersUseCase(FakeUserRepository())),
                ObserveExternalSpeakersUseCase(ObserveExternalDirectoryUseCase(externals)),
                ObserveCongregationTalksUseCase(
                    ObserveTalkCatalogUseCase(catalog),
                    ObserveTalkPlanningSettingsUseCase(FakeTalkPlanningSettingsRepository(), policy),
                ),
            ),
            policy,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun open(id: String) = state.items.first { it.request.id == id }

    /** Saves the open contact form with result REACHED. */
    private fun saveReached() {
        val form = (state.dialog as RequestDialog.Contact).form
        viewModel.contact.updateContactForm(form.copy(result = ContactResult.REACHED))
        viewModel.contact.saveContact()
    }

    @Test
    fun `a planner sees the open requests and may change them`() {
        viewModel.onCurrentUserChanged(planner)

        assertEquals(setOf("r1", "u1"), state.items.map { it.request.id }.toSet())
        assertTrue(state.canEdit)
        assertFalse(state.isLoading)
    }

    @Test
    fun `focusing a request shows all requests and highlights it`() = runTest {
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectFilter(RequestFilter.CONTACT)

        viewModel.focusRequest("u1")

        assertEquals(RequestFilter.ALL, state.filter)
        assertEquals("u1", state.focusedRequestId)
        assertEquals(state.visibleItems.indexOfFirst { it.request.id == "u1" }, state.focusedIndex)
    }

    @Test
    fun `the highlight ends after a few seconds`() = runTest {
        viewModel.onCurrentUserChanged(planner)

        viewModel.focusRequest("r1")
        advanceTimeBy(SpeakerRequestsViewModel.FOCUS_MILLIS - 1)
        runCurrent()
        assertEquals("r1", state.focusedRequestId)

        advanceTimeBy(2)
        runCurrent()
        assertNull(state.focusedRequestId)
    }

    @Test
    fun `the highlight waits for the list and survives loading the user`() = runTest {
        viewModel.focusRequest("r1")
        advanceTimeBy(SpeakerRequestsViewModel.FOCUS_MILLIS * 2)
        runCurrent()
        assertEquals("r1", state.focusedRequestId)

        viewModel.onCurrentUserChanged(planner)
        assertEquals("r1", state.focusedRequestId)

        advanceTimeBy(SpeakerRequestsViewModel.FOCUS_MILLIS + 1)
        runCurrent()
        assertNull(state.focusedRequestId)
    }

    @Test
    fun `an error banner above the list moves the focused index down`() = runTest {
        viewModel.onCurrentUserChanged(planner)
        viewModel.focusRequest("r1")
        val withoutBanner = assertNotNull(state.focusedIndex)

        assertEquals(withoutBanner + 1, state.copy(errorMessage = UiText(Res.string.request_error_save)).focusedIndex)
    }

    @Test
    fun `focusing a request that is gone highlights nothing visible`() = runTest {
        viewModel.onCurrentUserChanged(planner)

        viewModel.focusRequest("gone")

        assertNull(state.focusedIndex)
    }

    @Test
    fun `the slots are read once for list and free days`() {
        viewModel.onCurrentUserChanged(planner)

        assertEquals(1, schedule.observeAllCalls)
        assertEquals(listOf(freeSlot), state.assignableSlots)
    }

    @Test
    fun `speakers and talks are loaded once for a planner so that the contact menu has numbers`() {
        viewModel.onCurrentUserChanged(planner)

        assertEquals(
            listOf(
                ExternalSpeaker(
                    "e1",
                    "Extern",
                    "Eva",
                    "Nord",
                    congregationId = "g1",
                    circuitId = "c1",
                    circuitName = "Kreis Nord",
                ),
            ),
            state.externalSpeakers,
        )
        assertEquals(listOf(Talk(12, "Zwölf")), state.talks)
    }

    @Test
    fun `a helper sees the requests but may not change them`() {
        viewModel.onCurrentUserChanged(helper)

        assertTrue(state.externalSpeakers.isEmpty())

        assertEquals(2, state.items.size)
        assertFalse(state.canEdit)
        viewModel.contact.openContact(open("u1"))
        assertNull(state.dialog)
    }

    @Test
    fun `a contact attempt is added through the form with its reminder`() {
        viewModel.onCurrentUserChanged(planner)
        val remindOn = today.plus(DatePeriod(days = 3))

        viewModel.contact.openContact(open("u1"))
        val form = (state.dialog as RequestDialog.Contact).form
        viewModel.contact.updateContactForm(form.copy(note = "zurückrufen"))
        viewModel.contact.saveContact()
        assertNotNull(state.dialog, "without a result nothing is saved")

        viewModel.contact.updateContactForm(
            form.copy(result = ContactResult.NOT_REACHED, note = "zurückrufen", remindOn = remindOn),
        )
        viewModel.contact.saveContact()

        assertNull(state.dialog)
        val saved = requests.requests.value.first { it.id == "u1" }
        assertEquals(
            listOf(ContactAttempt(today, ContactKind.CALL, ContactResult.NOT_REACHED, "zurückrufen")),
            saved.contactAttempts,
        )
        assertEquals(remindOn, saved.remindOn)
    }

    @Test
    fun `the open contact form knows its request`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.contact.openContact(open("u1"))

        assertEquals(open("u1"), state.contactSubject)
    }

    @Test
    fun `launching a contact opens the form with that kind`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.contact.contactLaunched(open("u1"), ContactKind.WHATSAPP)

        val dialog = assertIs<RequestDialog.Contact>(state.dialog)
        assertEquals(ContactKind.WHATSAPP, dialog.form.kind)
        assertEquals(today, dialog.form.date)
        assertFalse(dialog.form.isDirty)
    }

    @Test
    fun `the filter narrows the list but keeps the counts`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.selectFilter(RequestFilter.CONTACT)

        assertEquals(RequestFilter.CONTACT, state.filter)
        assertEquals(2, state.visibleItems.size)
        assertEquals(2, state.counts[RequestFilter.ALL])
        viewModel.selectFilter(RequestFilter.CONFIRM)
        assertTrue(state.visibleItems.isEmpty())
    }

    @Test
    fun `accepting offers undo which restores the request`() {
        viewModel.onCurrentUserChanged(planner)
        val accepted = open("r1")

        viewModel.changes.accept(accepted)
        assertEquals(RequestUndo.Accepted(accepted), state.undo)

        viewModel.steps.undo()

        assertNull(state.undo)
        assertEquals("r1", schedule.slots.value.first { it.date == requestedSlot.date }.requestId)
        assertTrue(requests.requests.value.any { it.id == "r1" })
    }

    @Test
    fun `reverting contacted asks first and undo brings the attempt back`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.contact.openContact(open("u1"))
        saveReached()
        val reached = open("u1")

        viewModel.steps.askRevert(reached, RequestStep.CONTACTED)
        assertEquals(RequestDialog.RevertStep(reached, RequestStep.CONTACTED), state.dialog)
        viewModel.steps.confirmRevert()

        assertNull(state.dialog)
        assertTrue(requests.requests.value.first { it.id == "u1" }.contactAttempts.isEmpty())
        assertEquals(RequestStep.CONTACTED, open("u1").openStep)
        assertEquals(RequestUndo.ContactReverted(reached), state.undo)

        viewModel.steps.undo()

        assertNull(state.undo)
        assertEquals(
            ContactResult.REACHED,
            requests.requests.value.first {
                it.id == "u1"
            }.contactAttempts.single().result,
        )
    }

    @Test
    fun `releasing a day frees it and undo assigns it again`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.steps.askRevert(open("r1"), RequestStep.DATE_ASSIGNED)
        viewModel.steps.confirmRevert()

        assertNull(schedule.slots.value.first { it.date == requestedSlot.date }.requestId)
        assertNull(open("r1").slot)
        assertEquals("Gast", open("r1").request.speakerLastName)
        assertTrue(state.assignableSlots.any { it.date == requestedSlot.date })

        viewModel.steps.undo()

        assertEquals("r1", schedule.slots.value.first { it.date == requestedSlot.date }.requestId)
        assertEquals(requestedSlot.date, open("r1").slot?.date)
    }

    @Test
    fun `deleting an attempt on the contact page updates history and list`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.contact.openContact(open("u1"))
        saveReached()
        viewModel.contact.openContact(open("u1"))
        val attempt = open("u1").request.contactAttempts.single()

        viewModel.contact.deleteAttempt(attempt)

        assertTrue((state.dialog as RequestDialog.Contact).request.contactAttempts.isEmpty())
        assertTrue(open("u1").request.contactAttempts.isEmpty())
        assertTrue(requests.requests.value.first { it.id == "u1" }.contactAttempts.isEmpty())
    }

    @Test
    fun `a step that is not done cannot be reverted`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.steps.askRevert(open("u1"), RequestStep.CONTACTED)

        assertNull(state.dialog)
    }

    @Test
    fun `dismissing undo keeps the acceptance`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.accept(open("r1"))
        viewModel.steps.dismissUndo()

        assertNull(state.undo)
        assertNull(schedule.slots.value.first { it.date == requestedSlot.date }.requestId)
    }

    @Test
    fun `assigning a day keeps the reminder in the list`() {
        val remindOn = today.plus(DatePeriod(days = 2))
        requests.requests.value = listOf(dated, undated.copy(remindOn = remindOn))
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.openAssign(open("u1"))
        viewModel.changes.assign(freeSlot)

        assertEquals(remindOn, open("u1").request.remindOn)
    }

    @Test
    fun `accepting clears the request on the slot`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.accept(open("r1"))

        assertNull(schedule.slots.value.first { it.date == requestedSlot.date }.requestId)
        assertEquals(listOf("u1"), state.items.map { it.request.id })
    }

    @Test
    fun `declining asks first`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.askDecline(open("u1"))
        assertIs<RequestDialog.Decline>(state.dialog)
        assertTrue(requests.writes.isEmpty())

        viewModel.changes.confirmDecline()

        assertNull(state.dialog)
        assertEquals(listOf("r1"), state.items.map { it.request.id })
    }

    @Test
    fun `assigning offers free days and puts the request on the chosen one`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.openAssign(open("u1"))
        assertEquals(listOf(freeSlot), state.assignableSlots)
        viewModel.changes.assign(freeSlot)

        assertNull(state.dialog)
        assertEquals("u1", schedule.slots.value.first { it.date == freeSlot.date }.requestId)
    }

    @Test
    fun `a new request needs a speaker and is saved with the draft`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.draft.newRequest()
        viewModel.draft.saveNew()
        assertNotNull(state.errorMessage)

        viewModel.dismissError()
        viewModel.draft.selectExternalSpeaker(ExternalSpeaker("e1", "Extern", "Eva", "Nord"))
        viewModel.draft.selectTalk(Talk(12, "Zwölf"))
        viewModel.draft.updateNote("Frühjahr")
        viewModel.draft.saveNew()

        assertNull(state.dialog)
        val saved = requests.requests.value.first { it.id !in setOf("r1", "u1") }
        assertEquals("e1", saved.externalSpeakerId)
        assertEquals(12, saved.talkNumber)
        assertEquals("Frühjahr", saved.note)
    }

    @Test
    fun `a new request already delivered by the listener is listed once`() {
        // On Android the Firestore listener reports the local write before the save returns.
        viewModel.onCurrentUserChanged(planner)

        val next = state.withNewRequest(undated)

        assertEquals(1, next.items.count { it.request.id == "u1" })
        assertEquals(state.items, next.items)
    }

    @Test
    fun `two contacts in a row keep both while the list is not refreshed`() {
        requests.frozen = true
        schedule.frozen = true
        viewModel.onCurrentUserChanged(planner)

        viewModel.contact.openContact(open("u1"))
        saveReached()
        viewModel.contact.openContact(open("u1"))
        saveReached()

        assertEquals(
            listOf(ContactKind.CALL, ContactKind.CALL),
            requests.requests.value.first { it.id == "u1" }.contactAttempts.map { it.kind },
        )
    }

    @Test
    fun `an assigned day is taken at once while the list is not refreshed`() {
        requests.frozen = true
        schedule.frozen = true
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.openAssign(open("u1"))
        viewModel.changes.assign(freeSlot)

        assertEquals(freeSlot.date, open("u1").slot?.date)
        assertTrue(state.assignableSlots.isEmpty())
    }

    @Test
    fun `an accepted or declined request leaves the list at once`() {
        requests.frozen = true
        schedule.frozen = true
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.accept(open("r1"))
        viewModel.changes.askDecline(open("u1"))
        viewModel.changes.confirmDecline()

        assertTrue(state.items.isEmpty())
    }

    @Test
    fun `a failed load of speakers and talks shows the error and is tried again on the next open`() {
        catalog.observeError = IllegalStateException("offline")
        viewModel.onCurrentUserChanged(planner)
        assertNotNull(state.errorMessage)
        assertTrue(state.talks.isEmpty())

        catalog.observeError = null
        viewModel.dismissError()
        viewModel.draft.newRequest()

        assertEquals(listOf(Talk(12, "Zwölf")), state.talks)
    }

    @Test
    fun `a failed change shows the error and keeps the dialog`() {
        viewModel.onCurrentUserChanged(planner)
        requests.commitResult = Result.failure(IllegalStateException("offline"))

        viewModel.contact.openContact(open("u1"))
        saveReached()

        assertNotNull(state.errorMessage)
        assertNotNull(state.dialog)
        assertFalse(state.isSaving)
    }

    @Test
    fun `a target opens the new request dialog once the references are loaded`() {
        viewModel.openDraftFor(RequestTarget(12, externalSpeakerId = "e1"))
        assertNull(state.dialog)

        viewModel.onCurrentUserChanged(planner)

        val draft = assertIs<RequestDialog.New>(state.dialog).draft
        assertEquals("e1", draft.externalSpeakerId)
        assertEquals(12, draft.talkNumber)

        viewModel.dismissDialog()
        viewModel.onCurrentUserChanged(planner)
        assertNull(state.dialog)
    }

    @Test
    fun `a target is ignored without planning rights`() {
        viewModel.onCurrentUserChanged(helper)

        viewModel.openDraftFor(RequestTarget(12, externalSpeakerId = "e1"))

        assertNull(state.dialog)
    }
}
