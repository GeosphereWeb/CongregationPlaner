package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_cutoffs_not_saved
import congregationplaner.shared.generated.resources.planning_error_same_person
import congregationplaner.shared.generated.resources.planning_many_dates
import congregationplaner.shared.generated.resources.planning_many_dates_dative
import congregationplaner.shared.generated.resources.planning_no_permission
import congregationplaner.shared.generated.resources.planning_not_reassigned
import congregationplaner.shared.generated.resources.planning_reassigned
import congregationplaner.shared.generated.resources.planning_replace_request
import congregationplaner.shared.generated.resources.planning_talk_unavailable
import congregationplaner.shared.generated.resources.planning_time_changed
import congregationplaner.shared.generated.resources.planning_year_created_some
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.usecase.ObserveOwnCongregationUseCase
import de.geosphere.congregationplaner.congregation.testing.FakeCongregationMetadataRepository
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.permission.EventTypePolicy
import de.geosphere.congregationplaner.event.domain.usecase.ObserveEventTypesUseCase
import de.geosphere.congregationplaner.event.testing.FakeEventTypeRepository
import de.geosphere.congregationplaner.notification.domain.permission.NotificationPermissionPolicy
import de.geosphere.congregationplaner.notification.domain.usecase.NotifyConfirmedChangedUseCase
import de.geosphere.congregationplaner.notification.domain.usecase.SendNotificationUseCase
import de.geosphere.congregationplaner.notification.testing.FakeNotificationRepository
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MessageSender
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.BuildTalkCalendarFileUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.BuildWhatsAppMessagesUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ChangeYearSlotTimesUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CheckSlotTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ConfirmSpeakerUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CreateYearSlotsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteTalkSlotUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.IsSlotDateTakenUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.LoadDeferredRequestsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObservePlanningSlotsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkYearUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ReassignTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveEditedSlotUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.testing.FakeExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.testing.FakeSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveCongregationAbsencesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMessageTemplatesUseCase
import de.geosphere.congregationplaner.user.testing.FakeAbsenceRepository
import de.geosphere.congregationplaner.user.testing.FakeMessageTemplateRepository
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
class TalkScheduleViewModelTest {
    private val planner = AppUser(
        uid = "planner",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val viewer = planner.copy(
        uid = "viewer",
        roles = setOf(CongregationRole.TALK_PLANNER, CongregationRole.TASK_PLANNER),
    )
    private val member = AppUser(uid = "member", approved = true, congregation = testCongregation)
    private val admin = AppUser(
        uid = "admin",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        congregation = testCongregation,
    )

    private val october25 = TalkSlot(LocalDate(2026, 10, 25), LocalTime(17, 30))
    private val november1 = TalkSlot(LocalDate(2026, 11, 1), LocalTime(17, 30))
    private val kongress = EventType("kongress", "Kongress", cancelsTalk = true)

    private val speakerMember = AppUser(
        uid = "m1",
        approved = true,
        profile = MemberProfile(
            lastName = "Muster",
            firstName = "Max",
            gender = Gender.MALE,
            isSpeaker = true,
        ),
    )
    private val otherMember = AppUser(
        uid = "m2",
        approved = true,
        profile = MemberProfile(lastName = "Beispiel", firstName = "Tim"),
    )
    private val nameless = AppUser(uid = "m3", approved = true, profile = MemberProfile(isSpeaker = true))
    private val elder = AppUser(
        uid = "m4",
        approved = true,
        profile = MemberProfile(
            lastName = "Alt",
            firstName = "Anton",
            gender = Gender.MALE,
            baptized = true,
            appointment = Appointment.ELDER,
        ),
    )
    private val antonAlt = Chairman("m4", "Alt", "Anton")
    private val externalSpeaker =
        ExternalSpeaker(
            "e1",
            "Extern",
            "Eva",
            "Nord",
            congregationId = "g1",
            circuitId = "c1",
            circuitName = "Kreis Nord",
        )
    private val maxMuster = Speaker("m1", "Muster", "Max")

    private val activeTalk = Talk(12, "Der Weg zum Glück")
    private val pausedTalk = Talk(40, listOf(TalkVersion("Pausierter Vortrag", validTo = LocalDate(2000, 1, 1))))

    private lateinit var repository: FakeTalkScheduleRepository
    private lateinit var requests: FakeSpeakerRequestRepository
    private lateinit var eventTypes: FakeEventTypeRepository
    private lateinit var catalog: FakeTalkCatalogRepository
    private lateinit var users: FakeUserRepository
    private lateinit var externals: FakeExternalSpeakerDirectoryRepository
    private lateinit var congregations: FakeCongregationMetadataRepository
    private lateinit var settings: FakeTalkPlanningSettingsRepository
    private lateinit var templates: FakeMessageTemplateRepository
    private lateinit var notifications: FakeNotificationRepository
    private lateinit var viewModel: TalkScheduleViewModel
    private val absences =
        FakeAbsenceRepository(listOf(Absence("a", "m1", LocalDate(2027, 3, 7), LocalDate(2027, 3, 7))))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeTalkScheduleRepository(listOf(october25, november1))
        eventTypes = FakeEventTypeRepository(listOf(kongress))
        catalog = FakeTalkCatalogRepository(listOf(activeTalk, pausedTalk))
        users = FakeUserRepository(members = listOf(speakerMember, otherMember, nameless, elder))
        externals = FakeExternalSpeakerDirectoryRepository(
            listOf(ExternalCircuit("c1", "Kreis Nord")),
            listOf(ExternalCongregation("g1", "c1", "Nord")),
            listOf(VisitingSpeaker("e1", "g1", "Extern", "Eva")),
        )
        congregations = FakeCongregationMetadataRepository(
            listOf(CongregationMetadata(id = testCongregation.congregationId)),
        )
        settings = FakeTalkPlanningSettingsRepository()
        templates = FakeMessageTemplateRepository()
        notifications = FakeNotificationRepository()
        val policy = TalkSchedulePermissionPolicy()
        requests = FakeSpeakerRequestRepository(schedule = repository)
        val delete = DeleteTalkSlotUseCase(repository, requests, policy)
        viewModel = TalkScheduleViewModel(
            ObserveTalkYearUseCase(repository),
            SlotChangeUseCases(
                SaveEditedSlotUseCase(requests, policy),
                delete,
                ConfirmSpeakerUseCase(repository, policy),
                ReassignTalkUseCase(repository, policy),
                IsSlotDateTakenUseCase(),
                NotifyConfirmedChangedUseCase(
                    SendNotificationUseCase(notifications, NotificationPermissionPolicy(policy)),
                ),
            ),
            YearSetupUseCases(
                CreateYearSlotsUseCase(repository, congregations, policy),
                ChangeYearSlotTimesUseCase(repository, policy),
            ),
            ScheduleReferenceUseCases(
                ObserveEventTypesUseCase(eventTypes, EventTypePolicy()),
                ObserveCongregationTalksUseCase(
                    ObserveTalkCatalogUseCase(catalog),
                    ObserveTalkPlanningSettingsUseCase(settings, policy),
                ),
                ObserveTalkMembersUseCase(ObserveMembersUseCase(users)),
                ObserveExternalSpeakersUseCase(ObserveExternalDirectoryUseCase(externals)),
                ObserveTalkPlanningSettingsUseCase(settings, policy),
                SaveTalkPlanningSettingsUseCase(settings, policy),
                ObservePlanningSlotsUseCase(repository, ObserveTalkPlanningSettingsUseCase(settings, policy)),
                policy,
                UserPermissionPolicy(),
                ObserveMessageTemplatesUseCase(templates),
                BuildWhatsAppMessagesUseCase(BuildTalkCalendarFileUseCase()),
                ObserveOwnCongregationUseCase(congregations),
                CheckSlotTalkUseCase(),
                LoadDeferredRequestsUseCase(requests, policy),
                ObserveCongregationAbsencesUseCase(absences),
            ),
            policy,
            UserPermissionPolicy(),
        )
        viewModel.changeYear(2026)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.uiState.value

    @Test
    fun `planners see who is absent on a day`() {
        viewModel.onCurrentUserChanged(planner)

        assertEquals(setOf("m1"), state.absentOn(LocalDate(2027, 3, 7)))
        assertEquals(emptySet(), state.absentOn(LocalDate(2026, 10, 25)))
    }

    @Test
    fun `absences are not loaded without the right to see the members`() {
        viewModel.onCurrentUserChanged(member)

        assertEquals(emptyList(), state.absences)
    }

    @Test
    fun `the editor names the deferral of the chosen speaker`() {
        val deferred = SpeakerRequest(
            "d1",
            LocalDate(2026, 1, 1),
            speakerMemberId = "m1",
            speakerLastName = "Muster",
            deferredOn = LocalDate(2026, 1, 2),
        )
        requests.requests.value = listOf(deferred)
        viewModel.onCurrentUserChanged(planner)

        viewModel.selectSlot(november1)
        assertNull(state.editor!!.deferred)
        viewModel.picker.selectSpeaker(maxMuster)

        assertEquals(deferred, state.editor!!.deferred)
        assertFalse(state.editor!!.deletesDeferred)

        viewModel.selectSlot(TalkSlot(LocalDate(2099, 1, 4), LocalTime(17, 30)))
        viewModel.picker.selectSpeaker(maxMuster)

        assertTrue(state.editor!!.deletesDeferred)
    }

    @Test
    fun `the editor works without the deferred requests when loading fails`() {
        requests.loadError = IllegalStateException("offline")
        viewModel.onCurrentUserChanged(planner)

        viewModel.selectSlot(november1)
        viewModel.picker.selectSpeaker(maxMuster)

        assertNull(state.editor!!.deferred)
        assertNull(state.errorMessage)
    }

    @Test
    fun `the open slot carries the check of its talk against the talk list`() {
        viewModel.onCurrentUserChanged(planner)
        catalog.talks.value = listOf(activeTalk, pausedTalk)
        viewModel.selectSlot(november1.copy(talkNumber = 40, talkTitle = "Alter Titel"))

        val check = state.editor!!.talkCheck
        assertEquals("Pausierter Vortrag", check.outdatedTitle)
        assertEquals(40, check.inactiveNumber)
        assertEquals(listOf(12, 40), check.talksOnDate.map { it.number })
        assertEquals(
            UiText(Res.string.planning_talk_unavailable, listOf(40)),
            unavailableTalkHint(40),
        )
    }

    @Test
    fun `the own message templates and name are ready for the WhatsApp swipe`() {
        assertEquals(DEFAULT_MESSAGE_TEMPLATES, state.messageTemplates)

        viewModel.onCurrentUserChanged(planner.copy(profile = MemberProfile(lastName = "Planer", firstName = "Paul")))
        val own = listOf(MessageTemplate("Kurz", "Hallo {Vorname}"))
        templates.templates.value = own

        assertEquals(own, state.messageTemplates)
        assertEquals(MessageSender("Paul", "Planer"), state.messageSender)

        // The filled links are derived for every slot whose speaker has a mobile number.
        externals.speakers.value = listOf(VisitingSpeaker("e1", "g1", "Extern", "Eva", mobilePhone = "0170 1234567"))
        val planned = october25.copy(
            externalSpeakerId = "e1",
            speakerLastName = "Extern",
            speakerFirstName = "Eva",
            speakerCongregation = "Nord",
        )
        repository.slots.value = listOf(planned, november1)

        assertEquals(
            listOf(WhatsAppMessage("Kurz", "https://wa.me/491701234567?text=Hallo%20Eva", "Hallo Eva", "491701234567")),
            state.whatsAppMessages[planned.id],
        )
        assertEquals(emptyList(), state.whatsAppMessages[november1.id])
    }

    @Test
    fun `create year asks first and creates the missing slots after the confirmation`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.yearSetup.askCreate()

        assertTrue(state.confirmCreateYear)
        assertTrue(repository.createdSlots.isEmpty())

        viewModel.yearSetup.create()

        assertFalse(state.confirmCreateYear)
        assertFalse(state.isSaving)
        // The two existing slots are on Sundays and stay unchanged.
        assertEquals(50, repository.createdSlots.size)
        assertEquals(
            UiText(
                Res.string.planning_year_created_some,
                listOf(UiText(Res.string.planning_many_dates, listOf(50)), 2026, 2),
            ),
            state.infoMessage,
        )
        assertEquals(october25, state.slots.single { it.date == october25.date })
        assertEquals(november1, state.slots.single { it.date == november1.date })
        assertEquals(52, state.slots.size)
    }

    @Test
    fun `dismissing the question or the info message changes nothing else`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.yearSetup.askCreate()

        viewModel.yearSetup.dismissCreate()

        assertFalse(state.confirmCreateYear)
        assertTrue(repository.createdSlots.isEmpty())

        viewModel.yearSetup.askCreate()
        viewModel.yearSetup.create()
        viewModel.dismissInfo()
        assertNull(state.infoMessage)
    }

    @Test
    fun `create year shows the error and keeps the existing slots`() {
        viewModel.onCurrentUserChanged(planner)
        repository.createMissingResult = Result.failure(IllegalStateException("denied"))

        viewModel.yearSetup.askCreate()
        viewModel.yearSetup.create()

        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertNull(state.infoMessage)
        assertFalse(state.isSaving)
        assertEquals(listOf(october25, november1), state.slots)
    }

    @Test
    fun `create year is not possible without the permission to plan`() {
        viewModel.onCurrentUserChanged(member)

        viewModel.yearSetup.askCreate()
        viewModel.yearSetup.create()

        assertFalse(state.confirmCreateYear)
        assertTrue(repository.createdSlots.isEmpty())
        assertEquals(UiText(Res.string.planning_no_permission), state.errorMessage)
    }

    @Test
    fun `changing the year time asks first and then sets the time on all slots`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.yearSetup.askChangeTime()

        // The dialog starts with the most common time of the year.
        assertEquals(LocalTime(17, 30), state.yearTimeDialog)
        assertTrue(repository.savedSlots.isEmpty())

        viewModel.yearSetup.selectTime(LocalTime(9, 30))
        viewModel.yearSetup.changeTime()

        assertNull(state.yearTimeDialog)
        assertFalse(state.isSaving)
        assertEquals(listOf(october25, november1).map { it.copy(time = LocalTime(9, 30)) }, repository.savedSlots)
        assertEquals(
            UiText(
                Res.string.planning_time_changed,
                listOf(UiText(Res.string.planning_many_dates_dative, listOf(2)), 2026, "09:30"),
            ),
            state.infoMessage,
        )
    }

    @Test
    fun `dismissing the year time dialog changes nothing`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.yearSetup.askChangeTime()

        viewModel.yearSetup.dismissTime()
        viewModel.yearSetup.changeTime()

        assertNull(state.yearTimeDialog)
        assertTrue(repository.savedSlots.isEmpty())
    }

    @Test
    fun `changing the year time shows the error`() {
        viewModel.onCurrentUserChanged(planner)
        repository.saveResult = Result.failure(IllegalStateException("denied"))

        viewModel.yearSetup.askChangeTime()
        viewModel.yearSetup.selectTime(LocalTime(9, 30))
        viewModel.yearSetup.changeTime()

        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertNull(state.infoMessage)
        assertFalse(state.isSaving)
    }

    @Test
    fun `changing the year time is not possible without the permission to plan`() {
        viewModel.onCurrentUserChanged(member)

        viewModel.yearSetup.askChangeTime()

        assertNull(state.yearTimeDialog)
        assertEquals(UiText(Res.string.planning_no_permission), state.errorMessage)
    }

    @Test
    fun `status filter adds and removes statuses and survives a year change`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.toggleStatusFilter(SlotStatus.NOT_PLANNED)
        viewModel.toggleStatusFilter(SlotStatus.CANCELLED)
        assertEquals(setOf(SlotStatus.NOT_PLANNED, SlotStatus.CANCELLED), state.statusFilter)

        viewModel.toggleStatusFilter(SlotStatus.NOT_PLANNED)
        assertEquals(setOf(SlotStatus.CANCELLED), state.statusFilter)

        viewModel.changeYear(2027)
        assertEquals(setOf(SlotStatus.CANCELLED), state.statusFilter)
    }

    @Test
    fun `showing a date switches to its year and keeps the date for the list to jump to`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.showDate(LocalDate(2027, 1, 10))

        assertEquals(2027, state.year)
        assertEquals(LocalDate(2027, 1, 10), state.focusDate)
    }

    @Test
    fun `changing to another year drops the date to jump to`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.showDate(LocalDate(2027, 1, 10))

        viewModel.changeYear(2026)

        assertNull(state.focusDate)
    }

    @Test
    fun `planner sees the slots of the year and the week events`() {
        viewModel.onCurrentUserChanged(planner)

        assertTrue(state.canPlan)
        assertFalse(state.isLoading)
        assertEquals(listOf(october25, november1), state.slots)
        assertEquals(listOf(kongress), state.eventTypes)
        assertEquals(2026, repository.requestedYear)
    }

    @Test
    fun `planner loads the talk catalog and selects an active talk as snapshot`() {
        viewModel.onCurrentUserChanged(planner)
        assertEquals(listOf(activeTalk, pausedTalk), state.talks)

        viewModel.editor.newSlot()
        viewModel.picker.selectTalk(activeTalk)
        assertEquals(12, state.editor!!.slot.talkNumber)
        assertEquals("Der Weg zum Glück", state.editor!!.slot.talkTitle)

        viewModel.picker.selectTalk(null)
        assertNull(state.editor!!.slot.talkNumber)
        assertNull(state.editor!!.slot.talkTitle)
    }

    @Test
    fun `planner enters a talk and a speaker freely and saves them`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        viewModel.picker.selectSpeaker(maxMuster)

        viewModel.editor.update(state.editor!!.slot.withFreeTalk("Sondervortrag"))
        viewModel.picker.selectFreeSpeaker("Gast (Hamburg)")
        viewModel.changes.save()

        val saved = repository.savedSlots.single()
        assertNull(saved.talkNumber)
        assertEquals("Sondervortrag", saved.talkTitle)
        assertNull(saved.speakerMemberId)
        assertEquals("Gast (Hamburg)", saved.freeSpeakerName)
    }

    @Test
    fun `talk planner sees the speakers and selects one as snapshot`() {
        viewModel.onCurrentUserChanged(viewer)

        assertTrue(state.canViewMembers)
        assertEquals(listOf(maxMuster), state.speakers)

        viewModel.editor.newSlot()
        viewModel.picker.selectSpeaker(maxMuster)
        assertEquals("m1", state.editor!!.slot.speakerMemberId)
        assertEquals("Muster", state.editor!!.slot.speakerLastName)
        assertEquals("Max", state.editor!!.slot.speakerFirstName)

        viewModel.picker.selectSpeaker(null)
        assertNull(state.editor!!.slot.speakerMemberId)
        assertNull(state.editor!!.slot.speakerLastName)
        assertNull(state.editor!!.slot.speakerFirstName)
    }

    @Test
    fun `talk planner sees the chairmen and selects one as snapshot`() {
        viewModel.onCurrentUserChanged(viewer)

        assertEquals(listOf(antonAlt), state.chairmen)

        viewModel.editor.newSlot()
        viewModel.picker.selectChairman(antonAlt)
        assertEquals("m4", state.editor!!.slot.chairmanMemberId)
        assertEquals("Alt", state.editor!!.slot.chairmanLastName)
        assertEquals("Anton", state.editor!!.slot.chairmanFirstName)
        assertEquals(antonAlt, state.editor!!.slot.chairman)

        viewModel.picker.selectChairman(null)
        assertNull(state.editor!!.slot.chairmanMemberId)
        assertNull(state.editor!!.slot.chairmanLastName)
        assertNull(state.editor!!.slot.chairmanFirstName)
    }

    @Test
    fun `speaker and chairman cannot be the same member`() {
        viewModel.onCurrentUserChanged(viewer)
        viewModel.editor.newSlot()
        viewModel.picker.selectChairman(antonAlt)

        viewModel.picker.selectSpeaker(Speaker("m4", "Alt", "Anton"))

        assertNull(state.editor!!.slot.speakerMemberId)
        assertEquals(antonAlt, state.editor!!.slot.chairman)
        assertEquals(UiText(Res.string.planning_error_same_person), state.errorMessage)

        viewModel.dismissError()
        viewModel.picker.selectChairman(null)
        viewModel.picker.selectSpeaker(Speaker("m4", "Alt", "Anton"))
        assertEquals("m4", state.editor!!.slot.speakerMemberId)

        viewModel.picker.selectChairman(antonAlt)
        assertNull(state.editor!!.slot.chairmanMemberId)
        assertNotNull(state.errorMessage)

        viewModel.dismissError()
        viewModel.picker.selectExternalSpeaker(externalSpeaker)
        viewModel.picker.selectChairman(antonAlt)
        assertEquals(antonAlt, state.editor!!.slot.chairman)
    }

    @Test
    fun `chairman can still be selected when the talk is cancelled`() {
        viewModel.onCurrentUserChanged(viewer)
        viewModel.editor.newSlot()
        viewModel.editor.update(state.editor!!.slot.copy(talkCancelled = true))

        viewModel.picker.selectChairman(antonAlt)

        assertEquals(antonAlt, state.editor!!.slot.chairman)
    }

    @Test
    fun `external speakers load for planners`() {
        viewModel.onCurrentUserChanged(planner)

        assertEquals(listOf(externalSpeaker), state.externalSpeakers)

        viewModel.onCurrentUserChanged(member)
        assertTrue(state.externalSpeakers.isEmpty())
    }

    @Test
    fun `an external speaker replaces a member as speaker and vice versa`() {
        viewModel.onCurrentUserChanged(viewer)
        viewModel.editor.newSlot()
        viewModel.picker.selectSpeaker(maxMuster)

        viewModel.picker.selectExternalSpeaker(externalSpeaker)
        val external = state.editor!!.slot
        assertNull(external.speakerMemberId)
        // The slot stores only the names; the directory IDs are for filtering the picker.
        assertEquals(
            externalSpeaker.copy(congregationId = "", circuitId = "", circuitName = ""),
            external.externalSpeaker,
        )
        assertEquals("Nord", external.speakerCongregation)

        viewModel.picker.selectSpeaker(maxMuster)
        val member = state.editor!!.slot
        assertNull(member.externalSpeakerId)
        assertNull(member.speakerCongregation)
        assertEquals(maxMuster, member.speaker)

        viewModel.picker.selectExternalSpeaker(null)
        assertNull(state.editor!!.slot.speaker)
        assertNull(state.editor!!.slot.externalSpeaker)
    }

    @Test
    fun `talk planner sees the speakers of the members`() {
        viewModel.onCurrentUserChanged(planner)

        assertTrue(state.canPlan)
        assertTrue(state.canViewMembers)
        assertEquals(listOf(maxMuster), state.speakers)
        assertEquals(testCongregation, users.requestedCongregation)
    }

    @Test
    fun `losing the planner role clears the speakers`() {
        viewModel.onCurrentUserChanged(viewer)
        assertEquals(listOf(maxMuster), state.speakers)

        viewModel.onCurrentUserChanged(member)

        assertTrue(state.speakers.isEmpty())
        assertTrue(state.chairmen.isEmpty())
        assertFalse(state.canViewMembers)
    }

    @Test
    fun `an inactive talk cannot be selected`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()

        viewModel.picker.selectTalk(pausedTalk)

        assertNull(state.editor!!.slot.talkNumber)
    }

    @Test
    fun `talk helper sees the slots and speakers and cannot create a slot`() {
        val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
        repository.slots.value = listOf(october25)

        viewModel.onCurrentUserChanged(helper)
        viewModel.editor.newSlot()

        assertTrue(state.canView)
        assertFalse(state.canPlan)
        assertEquals(listOf(october25), state.slots)
        assertTrue(state.canViewMembers)
        assertTrue(state.speakers.isNotEmpty())
        assertTrue(state.talks.isEmpty())
        // Viewers load the event types too, for the icons in the list.
        assertEquals(listOf(kongress), state.eventTypes)
        assertNull(state.editor)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `switching from planner to helper closes a new slot but keeps a saved one`() {
        val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        assertNotNull(state.editor)

        viewModel.onCurrentUserChanged(helper)
        assertNull(state.editor)

        viewModel.editor.edit(october25)
        assertNotNull(state.editor)
        viewModel.onCurrentUserChanged(planner)
        viewModel.onCurrentUserChanged(helper)
        assertNotNull(state.editor)
        assertTrue(state.canView)
    }

    private val plannedSlot = october25.copy(
        talkNumber = 12,
        talkTitle = "Titel",
        speakerMemberId = "m1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
    )

    @Test
    fun `talk helper marks the speaker as informed and saves only that`() {
        val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
        repository.slots.value = listOf(plannedSlot)
        viewModel.onCurrentUserChanged(helper)

        viewModel.editor.edit(plannedSlot)
        viewModel.editor.setSpeakerInformed(true)
        assertTrue(state.editor!!.isDirty)
        viewModel.changes.save()

        assertEquals(listOf(plannedSlot.date to true), repository.confirmedUpdates)
        assertTrue(repository.savedSlots.isEmpty())
        assertFalse(state.editor!!.isDirty)
        assertTrue(state.editor!!.slot.confirmed)
        assertFalse(state.isSaving)
        assertNull(state.errorMessage)
        val (sender, notification) = notifications.sent.single()
        assertEquals("helper", sender)
        assertEquals("Redner informiert", notification.title)
    }

    @Test
    fun `planner taking back informed notifies and a failed notification keeps the saved slot`() {
        val confirmedSlot = plannedSlot.copy(confirmed = true)
        repository.slots.value = listOf(confirmedSlot)
        notifications.result = Result.failure(IllegalStateException("offline"))
        viewModel.onCurrentUserChanged(planner)

        viewModel.editor.edit(confirmedSlot)
        viewModel.editor.setSpeakerInformed(false)
        viewModel.changes.save()

        assertFalse(repository.savedSlots.single().confirmed)
        assertNull(state.errorMessage)
        assertFalse(state.editor!!.isDirty)

        notifications.result = Result.success(Unit)
        viewModel.editor.update(state.editor!!.slot.copy(note = "Neu"))
        viewModel.changes.save()
        assertEquals("Neu", repository.savedSlots.last().note)
        assertTrue(notifications.sent.isEmpty())
    }

    @Test
    fun `talk helper cannot mark an incomplete slot as informed`() {
        val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
        repository.slots.value = listOf(october25)
        viewModel.onCurrentUserChanged(helper)

        viewModel.editor.edit(october25)
        viewModel.editor.setSpeakerInformed(true)

        assertFalse(state.editor!!.slot.confirmed)
    }

    @Test
    fun `a failing informed save keeps the editor and shows the error`() {
        val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
        repository.slots.value = listOf(plannedSlot)
        repository.confirmResult = Result.failure(IllegalStateException("offline"))
        viewModel.onCurrentUserChanged(helper)

        viewModel.editor.edit(plannedSlot)
        viewModel.editor.setSpeakerInformed(true)
        viewModel.changes.save()

        assertEquals(UiText(Res.string.raw_text, listOf("offline")), state.errorMessage)
        assertTrue(state.editor!!.isDirty)
        assertFalse(state.isSaving)
    }

    @Test
    fun `discarding drops the informed change of the helper`() {
        val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
        repository.slots.value = listOf(plannedSlot)
        viewModel.onCurrentUserChanged(helper)

        viewModel.editor.edit(plannedSlot)
        viewModel.editor.setSpeakerInformed(true)
        viewModel.editor.discard()

        assertFalse(state.editor!!.slot.confirmed)
    }

    @Test
    fun `a member without roles cannot open an editor or mark informed`() {
        viewModel.onCurrentUserChanged(member)

        viewModel.editor.edit(plannedSlot)
        viewModel.editor.setSpeakerInformed(true)
        viewModel.changes.save()

        assertNull(state.editor)
        assertTrue(repository.confirmedUpdates.isEmpty())
    }

    @Test
    fun `member without permission does not load the catalog`() {
        viewModel.onCurrentUserChanged(member)

        assertTrue(state.talks.isEmpty())
    }

    @Test
    fun `member without permission neither loads nor edits`() {
        viewModel.onCurrentUserChanged(member)
        viewModel.editor.newSlot()

        assertFalse(state.canPlan)
        assertTrue(state.slots.isEmpty())
        assertNull(repository.requestedYear)
        assertNull(state.editor)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `congregation admin may not plan without the talk planner role`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.editor.newSlot()

        assertFalse(state.canPlan)
        assertNull(state.editor)
    }

    @Test
    fun `congregation admin with the talk planner role may plan`() {
        viewModel.onCurrentUserChanged(admin.copy(roles = setOf(CongregationRole.TALK_PLANNER)))
        viewModel.editor.newSlot()

        assertTrue(state.canPlan)
        assertNotNull(state.editor)
    }

    @Test
    fun `new slot starts in the selected year and week event presets cancelled flag`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        assertTrue(state.editor!!.isNew)
        assertEquals(2026, state.editor!!.slot.date.year)

        viewModel.picker.selectWeekEvent(kongress)
        assertEquals("kongress", state.editor!!.slot.weekEventId)
        assertEquals("Kongress", state.editor!!.slot.weekEventName)
        assertTrue(state.editor!!.slot.talkCancelled)

        viewModel.picker.selectWeekEvent(null)
        assertNull(state.editor!!.slot.weekEventId)
        assertNull(state.editor!!.slot.weekEventName)
    }

    @Test
    fun `saving a new slot stores it and keeps the editor open`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        val slot = TalkSlot(LocalDate(2026, 11, 8), LocalTime(10, 0))
        viewModel.editor.update(slot)

        viewModel.changes.save()

        assertEquals(listOf(slot), repository.savedSlots)
        assertEquals(slot, state.editor?.original)
        assertFalse(state.isSaving)
    }

    @Test
    fun `saving an absent speaker is refused`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        viewModel.editor.update(
            TalkSlot(LocalDate(2027, 3, 7), LocalTime(10, 0), speakerMemberId = "m1", speakerLastName = "Muster"),
        )

        viewModel.changes.save()

        assertTrue(repository.savedSlots.isEmpty())
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `saving on a day that already has a slot is refused`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        viewModel.editor.update(october25.copy(time = LocalTime(9, 0)))

        viewModel.changes.save()

        assertTrue(repository.savedSlots.isEmpty())
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `changing the date of an existing slot moves it`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.edit(october25)
        val moved = october25.copy(date = LocalDate(2026, 10, 24))
        viewModel.editor.update(moved)

        viewModel.changes.save()

        assertEquals(listOf(moved), repository.savedSlots)
        assertEquals(listOf(october25.date), repository.deletedDates)
    }

    @Test
    fun `a planner marks the speaker as requested and saving creates the request`() {
        viewModel.onCurrentUserChanged(planner)
        val planned = october25.copy(speakerMemberId = "m1", speakerLastName = "Muster", speakerFirstName = "Max")
        repository.slots.value = listOf(planned, november1)
        viewModel.editor.edit(planned)

        viewModel.editor.setRequested(true)
        viewModel.changes.save()

        val saved = repository.slots.value.first { it.date == october25.date }
        assertEquals(saved.requestId, requests.requests.value.single().id)
        assertEquals(saved, state.editor?.original)
    }

    @Test
    fun `replacing the speaker of a requested slot asks first and saves after confirmation`() {
        viewModel.onCurrentUserChanged(planner)
        val requested = october25.copy(
            speakerMemberId = "m1",
            speakerLastName = "Muster",
            speakerFirstName = "Max",
            requestId = "r1",
        )
        repository.slots.value = listOf(requested, november1)
        requests.requests.value = listOf(SpeakerRequest("r1", LocalDate(2026, 10, 1)))
        viewModel.editor.edit(requested)
        viewModel.editor.update(requested.copy(speakerMemberId = null, speakerLastName = null, speakerFirstName = null))

        viewModel.changes.save()

        assertEquals(UiText(Res.string.planning_replace_request, listOf("Muster, Max")), state.requestWarning)
        assertTrue(requests.writes.isEmpty())

        viewModel.changes.confirmRequestWarning()

        assertNull(state.requestWarning)
        assertTrue(requests.requests.value.isEmpty())
        assertNull(repository.slots.value.first { it.date == october25.date }.requestId)
    }

    @Test
    fun `dismissing the request warning keeps everything unsaved`() {
        viewModel.onCurrentUserChanged(planner)
        val requested = october25.copy(speakerLastName = "Gast", speakerFirstName = "", requestId = "r1")
        repository.slots.value = listOf(requested, november1)
        viewModel.editor.edit(requested)
        viewModel.editor.update(requested.copy(speakerLastName = null, speakerFirstName = null))
        viewModel.changes.save()

        viewModel.changes.dismissRequestWarning()

        assertNull(state.requestWarning)
        assertTrue(requests.writes.isEmpty())
        assertNotNull(state.editor)
    }

    @Test
    fun `deleting a requested slot deletes its request`() {
        viewModel.onCurrentUserChanged(planner)
        val requested = october25.copy(speakerLastName = "Gast", speakerFirstName = "", requestId = "r1")
        repository.slots.value = listOf(requested, november1)
        requests.requests.value = listOf(SpeakerRequest("r1", LocalDate(2026, 10, 1)))

        viewModel.changes.delete(requested)

        assertTrue(requests.requests.value.isEmpty())
        assertEquals(listOf(november1), repository.slots.value)
    }

    @Test
    fun `saving in another year switches the list to that year`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        viewModel.editor.update(TalkSlot(LocalDate(2027, 1, 3), LocalTime(17, 30)))

        viewModel.changes.save()

        assertEquals(2027, state.year)
        assertEquals(2027, repository.requestedYear)
    }

    @Test
    fun `failed save keeps the editor and shows the error`() {
        repository.saveResult = Result.failure(IllegalStateException("offline"))
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        viewModel.editor.update(TalkSlot(LocalDate(2026, 11, 8), LocalTime(10, 0)))

        viewModel.changes.save()

        assertEquals(UiText(Res.string.raw_text, listOf("offline")), state.errorMessage)
        assertTrue(state.editor!!.isNew)
        assertFalse(state.isSaving)
    }

    @Test
    fun `dismissing a load error loads the year again`() {
        repository.observeError = IllegalStateException("denied")
        viewModel.onCurrentUserChanged(planner)
        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertFalse(state.isLoading)

        repository.observeError = null
        viewModel.dismissError()

        assertNull(state.errorMessage)
        assertEquals(listOf(october25, november1), state.slots)
    }

    @Test
    fun `editor is locked while saving so the result cannot overwrite edits`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSlot()
        val slot = TalkSlot(LocalDate(2026, 11, 8), LocalTime(10, 0))
        viewModel.editor.update(slot)
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate

        viewModel.changes.save()
        assertTrue(state.isSaving)
        viewModel.editor.update(slot.copy(talkCancelled = true))
        viewModel.picker.selectWeekEvent(kongress)
        viewModel.editor.edit(october25)
        viewModel.editor.newSlot()
        assertEquals(slot, state.editor?.slot)

        gate.complete(Unit)
        assertFalse(state.isSaving)
        assertEquals(slot, state.editor?.original)
    }

    @Test
    fun `deleting the open slot closes the editor`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.edit(october25)

        viewModel.changes.delete(october25)

        assertEquals(listOf(october25.date), repository.deletedDates)
        assertNull(state.editor)
    }

    @Test
    fun `discard restores an existing slot and closes a new one`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.edit(october25)
        viewModel.editor.update(october25.copy(talkCancelled = true))
        viewModel.editor.discard()
        assertEquals(october25, state.editor?.slot)

        viewModel.editor.newSlot()
        viewModel.editor.discard()
        assertNull(state.editor)
    }

    @Test
    fun `planner sees and changes the cut-off dates which are saved at once`() {
        settings.settings.value = TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 14))
        viewModel.onCurrentUserChanged(planner)
        assertEquals(LocalDate(2024, 1, 14), state.planningSettings.talkFreeSince)

        viewModel.planningSettings.setSpeakerFreeSince(LocalDate(2025, 11, 2))
        viewModel.planningSettings.setTalkFreeSince(null)

        assertEquals(TalkPlanningSettings(speakerFreeSince = LocalDate(2025, 11, 2)), state.planningSettings)
        assertEquals(TalkPlanningSettings(speakerFreeSince = LocalDate(2025, 11, 2)), settings.saved.last())
        assertEquals(testCongregation, settings.requestedCongregation)
    }

    @Test
    fun `a failed save of the cut-off dates shows the error and a helper may not change them`() {
        settings.saveResult = Result.failure(IllegalStateException())
        viewModel.onCurrentUserChanged(planner)

        viewModel.planningSettings.setSpeakerFreeSince(LocalDate(2025, 11, 2))
        assertEquals(UiText(Res.string.planning_cutoffs_not_saved), state.errorMessage)

        settings.saveResult = Result.success(Unit)
        viewModel.dismissError()
        viewModel.onCurrentUserChanged(planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER)))
        viewModel.planningSettings.setTalkFreeSince(LocalDate(2024, 1, 14))

        assertTrue(settings.saved.isEmpty())
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `the editor gets the usage of all slots without the edited one and helpers load no slots of all years`() {
        val planned = october25.copy(talkNumber = 12, talkTitle = "Der Weg zum Glück", speakerMemberId = "m1")
            .copy(speakerLastName = "Muster", speakerFirstName = "Max")
        val earlier =
            TalkSlot(LocalDate(2025, 3, 2), LocalTime(17, 30), talkNumber = 12, talkTitle = "Der Weg zum Glück")
        repository.slots.value = listOf(earlier, planned, november1)
        settings.settings.value = TalkPlanningSettings(talkFreeSince = LocalDate(2025, 1, 1))
        viewModel.onCurrentUserChanged(planner)

        viewModel.editor.edit(planned)

        val usage = state.editorView!!.usage
        assertEquals(LocalDate(2025, 3, 2), usage.talkLastPlanned[12])
        assertTrue(usage.isTalkBlocked(12))
        assertEquals(null, usage.memberLastPlanned["m1"])
        assertEquals(3, state.planningSlots.size)

        viewModel.onCurrentUserChanged(planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER)))
        assertTrue(state.planningSlots.isEmpty())
    }

    private val plannedOctober = october25.copy(
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        speakerMemberId = "m1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
    )

    @Test
    fun `a planned talk is moved to a free day picked in the list`() {
        repository.slots.value = listOf(plannedOctober, november1)
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectSlot(plannedOctober)
        assertTrue(state.canStartReassign)

        viewModel.reassign.start()
        assertNull(state.editor)
        assertEquals(plannedOctober, state.reassign?.source)

        viewModel.selectSlot(november1)

        assertNull(state.reassign)
        assertEquals(12, repository.slots.value.single { it.date == november1.date }.talkNumber)
        assertNull(repository.slots.value.single { it.date == october25.date }.talkNumber)
        assertEquals(
            UiText(Res.string.planning_reassigned, listOf(LocalDate(2026, 10, 25), LocalDate(2026, 11, 1))),
            state.infoMessage,
        )
    }

    @Test
    fun `a planned target day asks before swapping and the same day cancels`() {
        val plannedNovember = november1.copy(talkNumber = 31, talkTitle = "Glück im Alltag")
        repository.slots.value = listOf(plannedOctober, plannedNovember)
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectSlot(plannedOctober)
        viewModel.reassign.start()

        viewModel.selectSlot(plannedNovember)
        assertEquals(plannedNovember, state.reassign?.swapTarget)
        assertTrue(repository.savedSlots.isEmpty())

        viewModel.reassign.dismissSwap()
        assertNull(state.reassign?.swapTarget)
        viewModel.selectSlot(plannedNovember)
        viewModel.reassign.confirmSwap()

        assertEquals(31, repository.slots.value.single { it.date == october25.date }.talkNumber)
        assertEquals(12, repository.slots.value.single { it.date == november1.date }.talkNumber)

        viewModel.selectSlot(plannedNovember)
        viewModel.reassign.start()
        viewModel.selectSlot(plannedNovember.copy())
        assertNull(state.reassign)
    }

    @Test
    fun `reassigning needs a saved unchanged slot with a talk or speaker`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.selectSlot(november1)
        assertFalse(state.canStartReassign)
        viewModel.reassign.start()
        assertNull(state.reassign)

        viewModel.selectSlot(plannedOctober)
        viewModel.editor.update(plannedOctober.copy(note = "geändert"))
        assertFalse(state.canStartReassign)

        repository.saveResult = Result.failure(IllegalStateException())
        viewModel.editor.discard()
        viewModel.selectSlot(plannedOctober)
        viewModel.reassign.start()
        viewModel.selectSlot(november1)
        assertEquals(UiText(Res.string.planning_not_reassigned), state.errorMessage)
        assertEquals(plannedOctober, state.reassign?.source)

        viewModel.reassign.cancel()
        assertNull(state.reassign)
    }
}
