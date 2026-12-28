package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_contact_created
import congregationplaner.shared.generated.resources.directory_contact_denied
import congregationplaner.shared.generated.resources.directory_contact_failed
import congregationplaner.shared.generated.resources.directory_contact_updated
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactsPermissionDenied
import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteExternalCircuitUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteExternalCongregationUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteVisitingSpeakerUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakerVisitsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveExternalCircuitUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveExternalCongregationUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerToPhoneContactsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveVisitingSpeakerUseCase
import de.geosphere.congregationplaner.talk.testing.FakeExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.testing.FakePhoneContactsRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ExternalDirectoryViewModelTest {
    private val planner = AppUser(
        uid = "planner",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val helper = planner.copy(uid = "helper", roles = setOf(CongregationRole.TALK_HELPER))
    private val member = AppUser(uid = "member", approved = true, congregation = testCongregation)

    private val north = ExternalCircuit("c1", "Nord")
    private val altdorf = ExternalCongregation("g1", "c1", "Altdorf")
    private val berg = VisitingSpeaker("s1", "g1", "Berg", "Lea", talkNumbers = listOf(12))

    private val visitDay = LocalDate(2024, 3, 3)
    private lateinit var repository: FakeExternalSpeakerDirectoryRepository
    private lateinit var schedule: FakeTalkScheduleRepository
    private lateinit var viewModel: ExternalDirectoryViewModel
    private lateinit var phoneBook: FakePhoneContactsRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeExternalSpeakerDirectoryRepository(listOf(north), listOf(altdorf), listOf(berg))
        schedule = FakeTalkScheduleRepository(
            listOf(
                TalkSlot(
                    date = visitDay,
                    time = LocalTime(10, 0),
                    speakerLastName = "Berg",
                    externalSpeakerId = "s1",
                ),
            ),
        )
        phoneBook = FakePhoneContactsRepository()
        viewModel = createViewModel()
    }

    private fun createViewModel(): ExternalDirectoryViewModel {
        val policy = TalkSchedulePermissionPolicy()
        return ExternalDirectoryViewModel(
            ObserveExternalDirectoryUseCase(repository),
            ObserveExternalSpeakerVisitsUseCase(schedule),
            ObserveTalkCatalogUseCase(FakeTalkCatalogRepository(listOf(Talk(12, "Der Weg zum Glück")))),
            DirectoryChangeUseCases(
                SaveExternalCircuitUseCase(repository, policy),
                SaveExternalCongregationUseCase(repository, policy),
                SaveVisitingSpeakerUseCase(repository, policy),
                DeleteExternalCircuitUseCase(repository, policy),
                DeleteExternalCongregationUseCase(repository, policy),
                DeleteVisitingSpeakerUseCase(repository, policy),
            ),
            SaveSpeakerToPhoneContactsUseCase(phoneBook),
            policy,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.uiState.value

    @Test
    fun `planner sees the directory`() {
        viewModel.onCurrentUserChanged(planner)

        assertTrue(state.canPlan)
        assertFalse(state.isLoading)
        assertEquals(listOf(north), state.directory.circuits)
        assertEquals(listOf(altdorf), state.directory.congregations)
        assertEquals(listOf(berg), state.directory.speakers)
        assertEquals(listOf(Talk(12, "Der Weg zum Glück")), state.talks)
    }

    @Test
    fun `filters apply at once and allow several choices and a name search`() {
        val south = ExternalCircuit("c2", "Süd")
        val zell = ExternalCongregation("g2", "c2", "Zell")
        repository.circuits.value += south
        repository.congregations.value += zell
        viewModel.onCurrentUserChanged(planner)

        viewModel.filter.toggleCongregation("g2")
        assertEquals(listOf(zell), state.visibleDirectory.congregations)
        assertTrue(state.filter.circuitIds.isEmpty())

        viewModel.filter.toggleCircuit("c1") // g2 belongs to the other circuit, so it is dropped
        assertEquals(DirectoryFilter(setOf("c1"), emptySet()), state.filter)
        assertEquals(listOf(altdorf), state.visibleDirectory.congregations)

        viewModel.filter.toggleCircuit("c2")
        assertEquals(2, state.visibleDirectory.congregations.size)

        viewModel.filter.clearCircuits()
        viewModel.filter.searchCongregations("ze")
        assertEquals("ze", state.congregationQuery)
        assertEquals(
            listOf("g2"),
            state.directory.congregationOptions(state.filter, state.congregationQuery).map {
                it.id
            },
        )

        viewModel.filter.toggleCongregation("g1")
        viewModel.filter.clearCongregations()
        assertFalse(state.filter.isActive)
        assertEquals("", state.congregationQuery)
    }

    @Test
    fun `a talk helper sees and opens entries but cannot create or change them`() {
        viewModel.onCurrentUserChanged(helper)

        assertTrue(state.canView)
        assertFalse(state.canPlan)
        assertEquals(listOf(berg), state.directory.speakers)

        viewModel.editor.newCircuit()
        viewModel.editor.newSpeaker("g1")
        assertNull(state.editor)

        viewModel.editor.select(berg)
        val opened = state.editor
        assertEquals("s1", opened?.id)

        viewModel.editor.update(ExternalDirectoryEditor.Speaker(berg.copy(lastName = "Neu"), "12", berg))
        assertEquals(opened, state.editor)
    }

    @Test
    fun `switching to the helper role keeps a saved entry but drops a new one`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)
        viewModel.onCurrentUserChanged(helper)
        assertEquals("s1", state.editor?.id)

        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newCircuit()
        viewModel.onCurrentUserChanged(helper)
        assertNull(state.editor)

        viewModel.dismissError()
        assertEquals(listOf(berg), state.directory.speakers)
    }

    @Test
    fun `member without permission sees nothing and cannot open an editor`() {
        viewModel.onCurrentUserChanged(member)
        viewModel.editor.newCircuit()

        assertFalse(state.canView)
        assertFalse(state.canPlan)
        assertFalse(state.isLoading)
        assertTrue(state.directory.circuits.isEmpty())
        assertNull(state.editor)
    }

    @Test
    fun `a new circuit is saved and stays open`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newCircuit()
        assertTrue(state.editor!!.isDirty)

        viewModel.editor.update(ExternalDirectoryEditor.Circuit(ExternalCircuit(name = " Süd ")))
        viewModel.changes.save()

        val editor = assertIs<ExternalDirectoryEditor.Circuit>(state.editor)
        assertEquals(ExternalCircuit("c-1", "Süd"), editor.circuit)
        assertEquals("c-1", editor.id)
        assertFalse(editor.isDirty)
        assertTrue(ExternalCircuit("c-1", "Süd") in state.directory.circuits)
        assertFalse(state.isSaving)
    }

    @Test
    fun `a new congregation and speaker are created below their parent`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.editor.newCongregation("c1")
        val congregation = assertIs<ExternalDirectoryEditor.Congregation>(state.editor)
        viewModel.editor.update(congregation.copy(congregation = congregation.congregation.copy(name = "Neustadt")))
        viewModel.changes.save()
        assertEquals(ExternalCongregation("g-1", "c1", "Neustadt"), repository.savedCongregations.single())

        viewModel.editor.newSpeaker("g-1")
        val speaker = assertIs<ExternalDirectoryEditor.Speaker>(state.editor)
        viewModel.editor.update(speaker.copy(speaker = speaker.speaker.copy(lastName = "Neu"), talksText = "45, 12 45"))
        viewModel.changes.save()

        val saved = repository.savedSpeakers.single()
        assertEquals("g-1", saved.congregationId)
        assertEquals(listOf(12, 45), saved.talkNumbers)
        assertEquals("12, 45", assertIs<ExternalDirectoryEditor.Speaker>(state.editor).talksText)
        assertTrue(saved in state.directory.speakers)
    }

    @Test
    fun `invalid talk numbers are not saved`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)
        val editor = assertIs<ExternalDirectoryEditor.Speaker>(state.editor)

        viewModel.editor.update(editor.copy(talksText = "12, abc"))
        viewModel.changes.save()

        assertNotNull(state.errorMessage)
        assertTrue(repository.savedSpeakers.isEmpty())
    }

    @Test
    fun `a rejected save shows the error and keeps the editor`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newCircuit()
        viewModel.editor.update(ExternalDirectoryEditor.Circuit(ExternalCircuit(name = "Süd")))
        repository.saveResult = Result.failure(IllegalStateException("offline"))

        viewModel.changes.save()

        assertEquals(UiText(Res.string.raw_text, listOf("offline")), state.errorMessage)
        assertNotNull(state.editor)
        assertFalse(state.isSaving)
    }

    @Test
    fun `an invalid name shows the validation error`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newCircuit()

        viewModel.changes.save()

        assertNotNull(state.errorMessage)
        assertTrue(repository.savedCircuits.isEmpty())
    }

    @Test
    fun `discard resets a saved entry and closes a new one`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(north)
        viewModel.editor.update(ExternalDirectoryEditor.Circuit(north.copy(name = "Geändert"), north))
        assertTrue(state.editor!!.isDirty)

        viewModel.editor.discard()
        assertEquals(ExternalDirectoryEditor.Circuit(north, north), state.editor)

        viewModel.editor.newCircuit()
        viewModel.editor.discard()
        assertNull(state.editor)
    }

    @Test
    fun `deleting removes the entry at once and closes its editor`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)

        viewModel.changes.delete(berg)

        assertEquals(listOf("s1"), repository.deletedIds)
        assertTrue(state.directory.speakers.isEmpty())
        assertNull(state.editor)
    }

    @Test
    fun `a circuit with congregations cannot be deleted`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.changes.delete(north)

        assertNotNull(state.errorMessage)
        assertEquals(listOf(north), state.directory.circuits)
        assertTrue(repository.deletedIds.isEmpty())
    }

    @Test
    fun `a failed delete shows the error`() {
        viewModel.onCurrentUserChanged(planner)
        repository.deleteResult = Result.failure(IllegalStateException("denied"))

        viewModel.changes.delete(berg)

        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertEquals(listOf(berg), state.directory.speakers)
        assertFalse(state.isDeleting)
    }

    @Test
    fun `talk numbers are parsed from comma semicolon or space separated text`() {
        assertEquals(listOf(12, 45, 101), parseTalkNumbers("101, 12;45 12"))
        assertEquals(emptyList(), parseTalkNumbers("  "))
        assertNull(parseTalkNumbers("12, x"))
        assertEquals("12, 45", listOf(12, 45).toText())
    }

    @Test
    fun `the speaker search narrows the list and counts as a filter`() {
        val zell = ExternalCongregation("g2", "c1", "Zell")
        val tim = VisitingSpeaker("s2", "g2", "Zorn", "Tim")
        repository.congregations.value += zell
        repository.speakers.value += tim
        viewModel.onCurrentUserChanged(planner)

        viewModel.filter.searchSpeakers("tim")

        assertEquals(listOf(tim), state.visibleDirectory.speakers)
        assertEquals(listOf(zell), state.visibleDirectory.congregations)
        assertTrue(state.isFiltered)
    }

    @Test
    fun `a speaker opened from the planning is selected once the directory is loaded`() {
        viewModel.openSpeaker("s1")
        assertNull(state.editor)

        viewModel.onCurrentUserChanged(planner)

        val editor = assertIs<ExternalDirectoryEditor.Speaker>(state.editor)
        assertEquals(berg, editor.original)
        assertFalse(state.isFiltered)
    }

    @Test
    fun `opening a speaker of a loaded directory resets filter and search`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.filter.searchSpeakers("nobody")
        viewModel.filter.toggleCircuit("c1")

        viewModel.openSpeaker("s1")

        assertEquals(berg, assertIs<ExternalDirectoryEditor.Speaker>(state.editor).original)
        assertEquals("", state.speakerQuery)
        assertFalse(state.filter.isActive)
    }

    @Test
    fun `an unknown speaker opens nothing`() {
        viewModel.onCurrentUserChanged(planner)

        viewModel.openSpeaker("gone")

        assertNull(state.editor)
    }

    @Test
    fun `the exclusion from planning is saved with the speaker`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)
        val editor = assertIs<ExternalDirectoryEditor.Speaker>(state.editor)

        viewModel.editor.update(editor.copy(speaker = berg.copy(excludedFromPlanning = true)))
        viewModel.changes.save()

        assertTrue(repository.speakers.value.single().excludedFromPlanning)
    }

    @Test
    fun `planner sees the visits of the speakers`() {
        viewModel.onCurrentUserChanged(planner)

        assertEquals(mapOf("s1" to SpeakerVisits(visitDay, 1)), state.visits)
    }

    @Test
    fun `a failing visit stream leaves the list without colors and without error`() {
        schedule.observeError = IllegalStateException("no access")

        viewModel.onCurrentUserChanged(planner)

        assertNull(state.visits)
        assertNull(state.errorMessage)
        assertEquals(listOf(berg), state.directory.speakers)
    }

    @Test
    fun `the visit list needs loaded visits`() {
        schedule.observeError = IllegalStateException("no access")
        viewModel.onCurrentUserChanged(planner)
        viewModel.setSortByLastVisit(true)

        assertTrue(state.sortByLastVisit)
        assertFalse(state.showsVisitList)
    }

    @Test
    fun `sorting by last visit shows the visit list`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.setSortByLastVisit(true)

        assertTrue(state.showsVisitList)
    }

    @Test
    fun `a user without planning view drops the visits`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.onCurrentUserChanged(member)

        assertNull(state.visits)
    }

    @Test
    fun `saving a speaker to contacts reports created and updated`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)
        assertTrue(state.showSaveToContacts)

        viewModel.contacts.saveToContacts()
        assertEquals(UiText(Res.string.directory_contact_created), state.contactsMessage)
        assertEquals("Altdorf", phoneBook.saved.single().organization)

        phoneBook.result = Result.success(PhoneContactSaved.UPDATED)
        viewModel.contacts.saveToContacts()
        assertEquals(UiText(Res.string.directory_contact_updated), state.contactsMessage)
        assertFalse(state.isSavingContact)

        viewModel.contacts.dismissMessage()
        assertNull(state.contactsMessage)
    }

    @Test
    fun `a refused permission is reported and nothing breaks`() {
        phoneBook.result = Result.failure(PhoneContactsPermissionDenied())
        viewModel.onCurrentUserChanged(helper)
        viewModel.editor.select(berg)

        viewModel.contacts.saveToContacts()

        assertEquals(UiText(Res.string.directory_contact_denied), state.contactsMessage)
    }

    @Test
    fun `any other failure gets a general message`() {
        phoneBook.result = Result.failure(IllegalStateException("boom"))
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)

        viewModel.contacts.saveToContacts()

        assertEquals(UiText(Res.string.directory_contact_failed), state.contactsMessage)
    }

    @Test
    fun `a second tap while saving is ignored`() {
        val gate = CompletableDeferred<Unit>()
        phoneBook.gate = gate
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)

        viewModel.contacts.saveToContacts()
        assertTrue(state.isSavingContact)
        viewModel.contacts.saveToContacts()
        gate.complete(Unit)

        assertEquals(1, phoneBook.saved.size)
        assertFalse(state.isSavingContact)
    }

    @Test
    fun `an unsaved speaker is not saved to contacts`() {
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.newSpeaker("g1")
        assertFalse(state.showSaveToContacts)

        viewModel.contacts.saveToContacts()

        assertTrue(phoneBook.saved.isEmpty())
    }

    @Test
    fun `contacts are offered to viewers with a phone book only`() {
        viewModel.onCurrentUserChanged(helper)
        assertTrue(state.canSaveToContacts)
        viewModel.onCurrentUserChanged(member)
        assertFalse(state.canSaveToContacts)

        phoneBook = FakePhoneContactsRepository(isAvailable = false)
        viewModel = createViewModel()
        viewModel.onCurrentUserChanged(planner)
        assertFalse(state.canSaveToContacts)
    }

    @Test
    fun `opening another speaker clears the message and frees a hanging save`() {
        val schulz = VisitingSpeaker("s2", "g1", "Schulz")
        phoneBook.gate = CompletableDeferred()
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)
        viewModel.contacts.saveToContacts()

        viewModel.editor.select(schulz)

        assertFalse(state.isSavingContact)
        assertNull(state.contactsMessage)
    }

    @Test
    fun `a late result is not shown at another speaker`() {
        val gate = CompletableDeferred<Unit>()
        phoneBook.gate = gate
        viewModel.onCurrentUserChanged(planner)
        viewModel.editor.select(berg)
        viewModel.contacts.saveToContacts()
        viewModel.editor.select(VisitingSpeaker("s2", "g1", "Schulz"))

        gate.complete(Unit)

        assertNull(state.contactsMessage)
    }
}
