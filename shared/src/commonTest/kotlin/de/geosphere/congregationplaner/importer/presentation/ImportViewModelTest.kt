package de.geosphere.congregationplaner.importer.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_choose_country_first
import congregationplaner.shared.generated.resources.import_export_all_years
import congregationplaner.shared.generated.resources.import_export_year
import congregationplaner.shared.generated.resources.import_read_failed
import congregationplaner.shared.generated.resources.import_save_failed
import congregationplaner.shared.generated.resources.import_source_schedule
import congregationplaner.shared.generated.resources.import_source_speakers
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.testing.FakeCongregationMetadataRepository
import de.geosphere.congregationplaner.event.domain.permission.EventTypePolicy
import de.geosphere.congregationplaner.event.domain.usecase.SaveEventTypeUseCase
import de.geosphere.congregationplaner.event.testing.FakeEventTypeRepository
import de.geosphere.congregationplaner.importer.data.ImportFileSource
import de.geosphere.congregationplaner.importer.domain.export.ExportKind
import de.geosphere.congregationplaner.importer.domain.export.ExportTableUseCase
import de.geosphere.congregationplaner.importer.domain.export.ExportTalkCatalogUseCase
import de.geosphere.congregationplaner.importer.domain.model.ImportRow
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import de.geosphere.congregationplaner.importer.domain.usecase.ImportReferenceDataUseCase
import de.geosphere.congregationplaner.importer.domain.usecase.ImportSource
import de.geosphere.congregationplaner.importer.domain.usecase.ImportSpeakerDirectoryUseCase
import de.geosphere.congregationplaner.importer.domain.usecase.ImportTalkScheduleUseCase
import de.geosphere.congregationplaner.importer.domain.usecase.PrepareImportUseCase
import de.geosphere.congregationplaner.organization.domain.model.CountryOption
import de.geosphere.congregationplaner.organization.testing.listCountries
import de.geosphere.congregationplaner.organization.testing.testCountry
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveExternalCircuitUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveExternalCongregationUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkSlotUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveVisitingSpeakerUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveWeekEventUseCase
import de.geosphere.congregationplaner.talk.testing.FakeExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.talk.testing.FakeWeekEventRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {
    private val globalAdmin = AppUser(uid = "admin", approved = true, isGlobalAdmin = true)
    private val planner = AppUser(
        uid = "planner",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val member = AppUser(uid = "member", approved = true, congregation = testCongregation)

    private class FakeFileSource(var result: Result<ImportTable?>, override val isAvailable: Boolean = true) :
        ImportFileSource {
        override suspend fun pickTable(title: String) = result

        val saved = mutableListOf<Pair<String, Set<String>>>()
        var saveResult: Result<Boolean> = Result.success(true)

        override suspend fun saveTable(fileName: String, table: ImportTable, dateHeaders: Set<String>) =
            saveResult.also { saved += fileName to dateHeaders }
    }

    private val today = LocalDate(2026, 11, 21)
    private val catalog = FakeTalkCatalogRepository()
    private val schedule = FakeTalkScheduleRepository()
    private val directory = FakeExternalSpeakerDirectoryRepository()
    private val reference = TalkReferenceDataPolicy()
    private val planning = TalkSchedulePermissionPolicy()
    private val talkTable = ImportTable(
        emptyList(),
        listOf(ImportRow(2, mapOf("Nummer" to "1", "Titel" to "Eins"))),
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        source: ImportFileSource,
        countries: List<CountryOption> = listOf(testCountry),
    ): ImportViewModel {
        val events = FakeWeekEventRepository()
        val eventTypes = FakeEventTypeRepository()
        val prepare = PrepareImportUseCase(
            events,
            eventTypes,
            SaveEventTypeUseCase(eventTypes, EventTypePolicy()),
            catalog,
            ObserveExternalDirectoryUseCase(directory),
            schedule,
            FakeCongregationMetadataRepository(listOf(CongregationMetadata(id = testCongregation.congregationId))),
            ImportReferenceDataUseCase(SaveWeekEventUseCase(events, reference), SaveTalkUseCase(catalog, reference)),
            ImportSpeakerDirectoryUseCase(
                SaveExternalCircuitUseCase(directory, planning),
                SaveExternalCongregationUseCase(directory, planning),
                SaveVisitingSpeakerUseCase(directory, planning),
            ),
            ImportTalkScheduleUseCase(SaveTalkSlotUseCase(schedule, planning)),
        )
        val export = ExportTableUseCase(planning, schedule, ObserveExternalDirectoryUseCase(directory))
        return ImportViewModel(
            source,
            prepare,
            reference,
            planning,
            listCountries(*countries.toTypedArray()),
            ImportExports(export, ExportTalkCatalogUseCase(reference, catalog)),
        )
    }

    @Test
    fun `sources follow the role`() {
        val source = FakeFileSource(Result.success(null))

        val admin = viewModel(source).apply { onCurrentUserChanged(globalAdmin) }
        val plannerSettings = viewModel(source).apply { onCurrentUserChanged(planner) }
        val plannerTab = viewModel(source).apply { onCurrentUserChanged(planner, ImportArea.TALK_PLANNING, today) }
        val adminTab = viewModel(source).apply { onCurrentUserChanged(globalAdmin, ImportArea.TALK_PLANNING, today) }
        val plain = viewModel(source).apply { onCurrentUserChanged(member, ImportArea.TALK_PLANNING, today) }

        assertEquals(listOf(ImportSource.WEEK_EVENTS, ImportSource.TALK_CATALOG), admin.uiState.value.allowedSources)
        assertTrue(admin.uiState.value.exportKinds.isEmpty())
        assertTrue(admin.uiState.value.canExportTalkCatalog)
        assertTrue(
            !plannerTab.uiState.value.canExportTalkCatalog && !plannerSettings.uiState.value.canExportTalkCatalog,
        )
        // The planner's imports moved from the settings to the talk planning tab.
        assertTrue(plannerSettings.uiState.value.allowedSources.isEmpty())
        assertEquals(listOf(ImportSource.SPEAKERS, ImportSource.SCHEDULE), plannerTab.uiState.value.allowedSources)
        assertEquals(listOf(ExportKind.SCHEDULE, ExportKind.SPEAKERS), plannerTab.uiState.value.exportKinds)
        assertTrue(adminTab.uiState.value.allowedSources.isEmpty() && adminTab.uiState.value.exportKinds.isEmpty())
        assertTrue(plain.uiState.value.allowedSources.isEmpty() && plain.uiState.value.exportKinds.isEmpty())
    }

    @Test
    fun `without a file dialog nothing is offered`() {
        val model = viewModel(FakeFileSource(Result.success(null), isAvailable = false))
        model.onCurrentUserChanged(globalAdmin)

        assertTrue(model.uiState.value.allowedSources.isEmpty())
    }

    @Test
    fun `choosing a file shows a preview and confirming writes and reports`() {
        val model = viewModel(FakeFileSource(Result.success(talkTable)))
        model.onCurrentUserChanged(globalAdmin)

        model.choose(ImportSource.TALK_CATALOG)
        val pending = assertNotNull(model.uiState.value.pending)
        assertEquals(1, pending.prepared.summaries.single().create)
        assertTrue(catalog.savedTalks.isEmpty()) // nothing is written before the confirmation

        model.confirm()
        assertEquals(listOf(Talk(1, "Eins")), catalog.savedTalks)
        assertEquals(listOf(testCountry.ref), catalog.countries.distinct())
        assertEquals(1, model.uiState.value.report?.created)
        assertNull(model.uiState.value.pending)
    }

    @Test
    fun `cancel and dismiss only close their own step`() {
        val model = viewModel(FakeFileSource(Result.success(talkTable)))
        model.onCurrentUserChanged(globalAdmin)
        model.choose(ImportSource.TALK_CATALOG)

        model.dismissReport() // no report yet: the preview stays
        assertNotNull(model.uiState.value.pending)

        model.confirm()
        model.cancel() // no preview any more: the report stays
        assertEquals(ImportSource.TALK_CATALOG, model.uiState.value.reportSource)

        model.dismissReport()
        assertEquals(ImportStep.Idle, model.uiState.value.step)
    }

    @Test
    fun `cancelling a choice or a preview writes nothing`() {
        val source = FakeFileSource(Result.success(null))
        val model = viewModel(source)
        model.onCurrentUserChanged(globalAdmin)

        model.choose(ImportSource.TALK_CATALOG) // dialog cancelled
        assertNull(model.uiState.value.pending)
        assertTrue(!model.uiState.value.isBusy)

        source.result = Result.success(talkTable)
        model.choose(ImportSource.TALK_CATALOG)
        model.cancel()
        assertNull(model.uiState.value.pending)
        assertTrue(catalog.savedTalks.isEmpty())
    }

    @Test
    fun `an unreadable file is an error and a source without permission is ignored`() {
        val model = viewModel(FakeFileSource(Result.failure(IllegalStateException("kaputt"))))
        model.onCurrentUserChanged(globalAdmin)

        model.choose(ImportSource.TALK_CATALOG)
        assertEquals(UiText(Res.string.import_read_failed, listOf("kaputt")), model.uiState.value.errorMessage)
        model.dismissError()
        assertNull(model.uiState.value.errorMessage)

        model.choose(ImportSource.SCHEDULE) // the global admin may not plan talks
        assertNull(model.uiState.value.pending)
        assertNull(model.uiState.value.errorMessage)
    }

    @Test
    fun `reference data needs a chosen country and planners get no country picker`() {
        val austria = CountryOption(testCountry.ref.copy(countryId = "at"), "Österreich")
        val model = viewModel(FakeFileSource(Result.success(talkTable)), listOf(testCountry, austria))
        model.onCurrentUserChanged(globalAdmin)
        assertTrue(model.uiState.value.needsCountry)

        model.choose(ImportSource.TALK_CATALOG)
        assertEquals(UiText(Res.string.import_choose_country_first), model.uiState.value.errorMessage)
        assertNull(model.uiState.value.pending)

        model.dismissError()
        model.countries.select(austria.ref)
        model.choose(ImportSource.TALK_CATALOG)
        model.confirm()
        assertEquals(listOf(austria.ref), catalog.countries.distinct())

        val plannerModel = viewModel(FakeFileSource(Result.success(null)))
        plannerModel.onCurrentUserChanged(planner, ImportArea.TALK_PLANNING, today)
        assertTrue(!plannerModel.uiState.value.needsCountry && plannerModel.uiState.value.country.countries.isEmpty())
    }

    @Test
    fun `export offers the schedule per year and saves the file with its date column`() {
        val source = FakeFileSource(Result.success(null))
        val model = viewModel(source).apply { onCurrentUserChanged(planner, ImportArea.TALK_PLANNING, today) }

        val schedule = UiText(Res.string.import_source_schedule)
        assertEquals(
            listOf(
                UiText(Res.string.import_export_year, listOf(schedule, 2026)),
                UiText(Res.string.import_export_year, listOf(schedule, 2027)),
                UiText(Res.string.import_export_all_years, listOf(schedule)),
                UiText(Res.string.import_source_speakers),
            ),
            model.uiState.value.exportOptions.map { it.label },
        )
        model.export(ExportKind.SCHEDULE, 2027)

        assertEquals(listOf("Export_Vortragsplanung_2027.xlsx" to setOf("Datum")), source.saved)
        assertEquals("Export_Vortragsplanung_2027.xlsx", model.uiState.value.savedFile)
        model.dismissSaved()
        model.export(ExportKind.SCHEDULE, null)
        assertEquals("Export_Vortragsplanung_alle_Jahre.xlsx", source.saved.last().first)
        model.dismissSaved()
        assertNull(model.uiState.value.savedFile)
    }

    @Test
    fun `a cancelled or failed save is no success`() {
        val source = FakeFileSource(Result.success(null)).apply { saveResult = Result.success(false) }
        val model = viewModel(source).apply { onCurrentUserChanged(planner, ImportArea.TALK_PLANNING, today) }

        model.export(ExportKind.SPEAKERS, 2026)
        assertNull(model.uiState.value.savedFile)
        assertNull(model.uiState.value.errorMessage)

        source.saveResult = Result.failure(IllegalStateException("voll"))
        model.export(ExportKind.SPEAKERS, 2026)
        assertEquals(UiText(Res.string.import_save_failed, listOf("voll")), model.uiState.value.errorMessage)
        assertTrue(!model.uiState.value.isBusy)
    }

    @Test
    fun `export is ignored outside the talk planning`() {
        val source = FakeFileSource(Result.success(null))
        val model = viewModel(source).apply { onCurrentUserChanged(planner) }

        model.export(ExportKind.SCHEDULE, 2026)

        assertTrue(source.saved.isEmpty())
    }

    @Test
    fun `the global admin exports the talk list of the chosen country`() {
        val source = FakeFileSource(Result.success(null))
        catalog.talks.value = listOf(Talk(1, "Eins"))
        val model = viewModel(source).apply { onCurrentUserChanged(globalAdmin) }

        model.exportTalkCatalog()

        assertEquals(listOf("Export_tblVortaege.xlsx" to setOf("Gültig ab", "Gültig bis")), source.saved)
        assertEquals(listOf(testCountry.ref), catalog.countries.takeLast(1))
        assertEquals("Export_tblVortaege.xlsx", model.uiState.value.savedFile)
    }

    @Test
    fun `a talk planner cannot export the talk list`() {
        val source = FakeFileSource(Result.success(null))
        val model = viewModel(source).apply { onCurrentUserChanged(planner, ImportArea.TALK_PLANNING, today) }

        model.exportTalkCatalog()

        assertTrue(source.saved.isEmpty())
    }
}
