package de.geosphere.congregationplaner.talk.presentation.reference

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_error_missing_number
import congregationplaner.shared.generated.resources.catalog_error_number_taken
import congregationplaner.shared.generated.resources.catalog_problem_overlap
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.organization.domain.model.CountryOption
import de.geosphere.congregationplaner.organization.testing.FakeCountryRepository
import de.geosphere.congregationplaner.organization.testing.listCountries
import de.geosphere.congregationplaner.organization.testing.testCountry
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.TalkVersionProblem
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.CheckNewTalkNumberUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CleanTalkNumberInputUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.DeleteTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.EditTalkVersionsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SetCountryTalkPauseUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.TalkVersionEdit
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseEditor
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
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
class TalkCatalogManagementViewModelTest {
    private val admin = AppUser(uid = "admin", isGlobalAdmin = true)
    private val congregationAdmin =
        AppUser(uid = "ca", approved = true, roles = setOf(CongregationRole.CONGREGATION_ADMIN))
    private val first = Talk(1, "Erster Vortrag")
    private val second = Talk(2, listOf(TalkVersion("Zweiter Vortrag", validTo = LocalDate(2000, 1, 1))))

    private val austria = CountryOption(testCountry.ref.copy(countryId = "at"), "Österreich")
    private lateinit var countries: FakeCountryRepository
    private lateinit var catalog: FakeTalkCatalogRepository
    private lateinit var viewModel: TalkCatalogManagementViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        catalog = FakeTalkCatalogRepository(listOf(second, first))
        countries = FakeCountryRepository(listOf(testCountry))
        val policy = TalkReferenceDataPolicy()
        viewModel = TalkCatalogManagementViewModel(
            ObserveTalkCatalogUseCase(catalog),
            TalkCatalogWrites(
                SaveTalkUseCase(catalog, policy),
                DeleteTalkUseCase(catalog, policy),
                SetCountryTalkPauseUseCase(catalog, policy),
            ),
            policy,
            TalkInputUseCases(
                CleanTalkNumberInputUseCase(),
                CheckNewTalkNumberUseCase(),
                EditTalkVersionsUseCase(),
            ),
            listCountries(countries),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.uiState.value

    @Test
    fun `global admin sees the sorted talk list`() {
        viewModel.onCurrentUserChanged(admin)

        assertTrue(state.canManage)
        assertFalse(state.isLoading)
        assertEquals(listOf(first, second), state.talks)
        assertEquals(testCountry.ref, state.country.selected)
        assertEquals(listOf(testCountry.ref), catalog.countries)
    }

    @Test
    fun `with several countries the admin chooses one before the list loads`() {
        countries = FakeCountryRepository(listOf(testCountry, austria))
        setUpWithCountries()
        viewModel.onCurrentUserChanged(admin)

        assertNull(state.country.selected)
        assertEquals(listOf(testCountry, austria), state.country.countries) // sorted by name
        assertFalse(state.isLoading)
        assertTrue(state.talks.isEmpty())
        viewModel.newTalk()
        assertNull(state.editor)

        viewModel.countries.select(austria.ref)
        assertEquals(listOf(first, second), state.talks)
        viewModel.editTalk(first)
        viewModel.countries.select(testCountry.ref)

        assertNull(state.editor) // the open talk belonged to the other country
        assertEquals(listOf(austria.ref, testCountry.ref), catalog.countries)
        viewModel.newTalk()
        viewModel.updateEditor(state.editor!!.copy(numberText = "5", versions = listOf(TalkVersion("Neu"))))
        viewModel.save()
        assertEquals(testCountry.ref, catalog.countries.last())
    }

    @Test
    fun `a failed country list is shown and can be retried`() {
        countries.failure = IllegalStateException("offline")
        viewModel.onCurrentUserChanged(admin)

        assertEquals(rawText("offline"), state.country.errorMessage)
        assertNull(state.country.selected)

        countries.failure = null
        viewModel.countries.retry()
        assertNull(state.country.errorMessage)
        assertEquals(testCountry.ref, state.country.selected)
        assertEquals(listOf(first, second), state.talks)
    }

    @Test
    fun `countries are loaded once and unknown countries are ignored`() {
        viewModel.onCurrentUserChanged(admin)
        val reads = countries.reads
        viewModel.onCurrentUserChanged(admin)
        viewModel.countries.select(austria.ref)

        assertEquals(reads, countries.reads)
        assertEquals(testCountry.ref, state.country.selected)
    }

    private fun setUpWithCountries() {
        val policy = TalkReferenceDataPolicy()
        viewModel = TalkCatalogManagementViewModel(
            ObserveTalkCatalogUseCase(catalog),
            TalkCatalogWrites(
                SaveTalkUseCase(catalog, policy),
                DeleteTalkUseCase(catalog, policy),
                SetCountryTalkPauseUseCase(catalog, policy),
            ),
            policy,
            TalkInputUseCases(
                CleanTalkNumberInputUseCase(),
                CheckNewTalkNumberUseCase(),
                EditTalkVersionsUseCase(),
            ),
            listCountries(countries),
        )
    }

    @Test
    fun `other users neither load nor edit`() {
        viewModel.onCurrentUserChanged(congregationAdmin)
        viewModel.newTalk()

        assertFalse(state.canManage)
        assertTrue(state.talks.isEmpty())
        assertFalse(state.isLoading)
        assertNull(state.editor)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `a new talk takes at most four digits and can be saved`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.newTalk()
        assertTrue(state.editor!!.isNew)

        viewModel.updateEditor(
            state.editor!!.copy(numberText = "1a2b3456789", versions = listOf(TalkVersion("  Neu  "))),
        )
        assertEquals("1234", state.editor!!.numberText)

        viewModel.save()

        val saved = Talk(1234, "Neu")
        assertEquals(listOf(saved), catalog.savedTalks)
        assertEquals(saved, state.editor!!.original)
        assertFalse(state.editor!!.isNew)
        assertFalse(state.isSaving)
    }

    @Test
    fun `the number of an existing talk cannot change`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.editTalk(first)

        viewModel.updateEditor(
            state.editor!!.copy(
                numberText = "99",
                versions = listOf(TalkVersion("Anders", validTo = LocalDate(2000, 1, 1))),
            ),
        )

        assertEquals("1", state.editor!!.numberText)
        assertEquals(Talk(1, listOf(TalkVersion("Anders", validTo = LocalDate(2000, 1, 1)))), state.editor!!.talk)
        assertTrue(state.editor!!.isDirty)

        viewModel.save()
        assertEquals(
            listOf(Talk(1, listOf(TalkVersion("Anders", validTo = LocalDate(2000, 1, 1))))),
            catalog.savedTalks,
        )
    }

    @Test
    fun `versions are added edited removed and saved`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.editTalk(first)

        assertTrue(state.editor!!.canAddVersion)
        assertFalse(state.editor!!.canRemoveVersion)
        viewModel.versions.edit(TalkVersionEdit.Add(LocalDate(2027, 1, 1)))
        val added = state.editor!!.versions[1]
        assertEquals(TalkVersion(first.versions.single().title, validFrom = LocalDate(2027, 1, 1)), added)
        assertEquals(TalkVersionProblem.OVERLAP, state.editor!!.problem)

        val old = state.editor!!.versions[0]
        viewModel.versions.edit(TalkVersionEdit.Change(0, old.copy(validTo = LocalDate(2026, 12, 31))))
        viewModel.versions.edit(TalkVersionEdit.Change(1, added.copy(title = "Neu")))
        assertNull(state.editor!!.problem)
        viewModel.versions.edit(TalkVersionEdit.Add(LocalDate(2028, 1, 1)))
        viewModel.versions.edit(TalkVersionEdit.Remove(2))
        viewModel.save()

        val saved = catalog.savedTalks.single()
        assertEquals(
            listOf(old.copy(validTo = LocalDate(2026, 12, 31)), TalkVersion("Neu", validFrom = LocalDate(2027, 1, 1))),
            saved.versions,
        )
        assertEquals("Neu", saved.titleOn(LocalDate(2027, 6, 1)))
    }

    @Test
    fun `no more versions than allowed`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.editTalk(first)
        repeat(Talk.MAX_VERSIONS + 2) { day ->
            viewModel.versions.edit(TalkVersionEdit.Add(LocalDate(2027, 1, day + 1)))
        }

        assertEquals(Talk.MAX_VERSIONS, state.editor!!.versions.size)
        assertFalse(state.editor!!.canAddVersion)
    }

    @Test
    fun `each version problem has a hint`() {
        val texts = TalkVersionProblem.entries.map { talkVersionProblemText(it) }
        assertEquals(texts.size, texts.distinct().size)
        assertEquals(UiText(Res.string.catalog_problem_overlap), talkVersionProblemText(TalkVersionProblem.OVERLAP))
    }

    @Test
    fun `a missing or already used number is refused`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.newTalk()
        viewModel.updateEditor(state.editor!!.copy(numberText = "", versions = listOf(TalkVersion("Titel"))))

        viewModel.save()
        assertEquals(UiText(Res.string.catalog_error_missing_number), state.errorMessage)

        viewModel.dismissError()
        viewModel.updateEditor(state.editor!!.copy(numberText = "1"))
        viewModel.save()
        assertEquals(UiText(Res.string.catalog_error_number_taken, listOf(1)), state.errorMessage)
        assertTrue(catalog.savedTalks.isEmpty())
    }

    @Test
    fun `invalid input and repository failures show a message and keep the editor`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.newTalk()
        viewModel.updateEditor(state.editor!!.copy(numberText = "5", versions = listOf(TalkVersion(" "))))

        viewModel.save()
        assertNotNull(state.errorMessage)
        assertFalse(state.isSaving)

        viewModel.dismissError()
        viewModel.updateEditor(state.editor!!.copy(versions = listOf(TalkVersion("Titel"))))
        catalog.saveResult = Result.failure(IllegalStateException("offline"))
        viewModel.save()
        assertEquals(UiText(Res.string.raw_text, listOf("offline")), state.errorMessage)
        assertTrue(state.editor!!.isNew)
    }

    @Test
    fun `deleting the open talk closes the editor and failures are reported`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.editTalk(first)

        viewModel.delete(first)

        assertEquals(listOf(1), catalog.deletedNumbers)
        assertNull(state.editor)
        assertEquals(listOf(second), state.talks)

        catalog.deleteResult = Result.failure(IllegalStateException("denied"))
        viewModel.delete(second)
        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
    }

    @Test
    fun `closing the editor discards it and a load error is retried when dismissed`() {
        catalog.observeError = IllegalStateException("denied")
        viewModel.onCurrentUserChanged(admin)
        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertFalse(state.isLoading)

        catalog.observeError = null
        viewModel.dismissError()
        assertNull(state.errorMessage)
        assertEquals(listOf(first, second), state.talks)

        assertFalse(state.hasDetail)
        viewModel.newTalk()
        assertTrue(state.hasDetail)
        viewModel.cancelEditing()
        assertNull(state.editor)
        assertFalse(state.hasDetail)
    }

    @Test
    fun `saving and deleting update the list before the snapshot flow delivers`() {
        catalog.publishesChanges = false
        viewModel.onCurrentUserChanged(admin)
        viewModel.newTalk()
        viewModel.updateEditor(state.editor!!.copy(numberText = "3", versions = listOf(TalkVersion("Dritter"))))

        viewModel.save()
        assertEquals(listOf(first, second, Talk(3, "Dritter")), state.talks)

        viewModel.delete(first)
        assertEquals(listOf(second, Talk(3, "Dritter")), state.talks)
    }

    @Test
    fun `losing the permission clears the list and the editor`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.editTalk(first)

        viewModel.onCurrentUserChanged(congregationAdmin)

        assertTrue(state.talks.isEmpty())
        assertNull(state.editor)
    }

    @Test
    fun `switching a talk off stores a permanent country pause and opens the page`() {
        viewModel.onCurrentUserChanged(admin)
        catalog.publishesChanges = false

        viewModel.pause.onSwitch(1, on = false)

        assertEquals(listOf<Pair<Int, TalkPause?>>(1 to TalkPause()), catalog.savedPauses)
        assertEquals(TalkPauseEditor(1, from = null, to = null), state.pauseEditor)
        // Shown at once, even before the snapshot flow delivers.
        assertEquals(TalkPause(), state.talks.single { it.number == 1 }.pause)
    }

    @Test
    fun `saving the pause page stores the period`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.pause.onSwitch(1, on = false)
        val from = LocalDate(2027, 3, 1)
        val to = LocalDate(2027, 5, 31)

        viewModel.pause.onFromChange(from)
        viewModel.pause.onToChange(to)
        viewModel.pause.save()

        assertEquals(1 to TalkPause(from, to), catalog.savedPauses.last())
        assertNull(state.pauseEditor)
        assertEquals(TalkPause(from, to), state.talks.single { it.number == 1 }.pause)
    }

    @Test
    fun `a pause ending before it starts is not saved`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.pause.onSwitch(1, on = false)
        val saves = catalog.savedPauses.size

        viewModel.pause.onFromChange(LocalDate(2027, 5, 31))
        viewModel.pause.onToChange(LocalDate(2027, 3, 1))
        viewModel.pause.save()

        assertEquals(saves, catalog.savedPauses.size)
        assertFalse(state.pauseEditor!!.isValid)
    }

    @Test
    fun `switching a talk on removes the country pause`() {
        viewModel.onCurrentUserChanged(admin)
        viewModel.pause.onSwitch(1, on = false)

        viewModel.pause.onSwitch(1, on = true)

        assertEquals(1 to null, catalog.savedPauses.last())
        assertNull(state.pauseEditor)
        assertNull(state.talks.single { it.number == 1 }.pause)
    }

    @Test
    fun `a paused talk opens the page with its period and closing keeps the pause`() {
        val pause = TalkPause(from = LocalDate(2027, 3, 1))
        catalog.talks.value = listOf(first.copy(pause = pause), second)
        viewModel.onCurrentUserChanged(admin)

        viewModel.pause.open(1)
        assertEquals(TalkPauseEditor(1, from = pause.from, to = null), state.pauseEditor)

        viewModel.pause.close()
        assertNull(state.pauseEditor)
        assertEquals(pause, state.talks.single { it.number == 1 }.pause)
        assertTrue(catalog.savedPauses.isEmpty())
    }

    @Test
    fun `a failed pause save shows an error and opens no page`() {
        viewModel.onCurrentUserChanged(admin)
        catalog.setPauseResult = Result.failure(IllegalStateException("denied"))

        viewModel.pause.onSwitch(1, on = false)

        assertEquals(UiText(Res.string.raw_text, listOf("denied")), state.errorMessage)
        assertNull(state.pauseEditor)
        assertNull(state.talks.single { it.number == 1 }.pause)
    }

    @Test
    fun `a paused talk keeps its pause when its versions are saved`() {
        val pause = TalkPause(to = LocalDate(2027, 5, 31))
        catalog.talks.value = listOf(first.copy(pause = pause), second)
        viewModel.onCurrentUserChanged(admin)
        viewModel.editTalk(state.talks.single { it.number == 1 })
        assertFalse(state.editor!!.isDirty)

        viewModel.versions.edit(TalkVersionEdit.Change(0, TalkVersion("Neuer Titel")))
        viewModel.save()

        assertEquals(pause, state.talks.single { it.number == 1 }.pause)
        assertEquals(pause, catalog.talks.value.single { it.number == 1 }.pause)
        assertFalse(state.editor!!.isDirty)
    }

    @Test
    fun `changing the country closes the pause page`() {
        countries = FakeCountryRepository(listOf(testCountry, austria))
        setUpWithCountries()
        viewModel.onCurrentUserChanged(admin)
        viewModel.countries.select(austria.ref)
        viewModel.pause.onSwitch(1, on = false)

        viewModel.countries.select(testCountry.ref)

        assertNull(state.pauseEditor)
    }
}
