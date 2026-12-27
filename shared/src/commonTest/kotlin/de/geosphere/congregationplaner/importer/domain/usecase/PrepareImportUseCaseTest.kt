package de.geosphere.congregationplaner.importer.domain.usecase

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_invalid_row
import congregationplaner.shared.generated.resources.import_label_circuits
import congregationplaner.shared.generated.resources.import_label_congregations
import congregationplaner.shared.generated.resources.import_label_event_types
import congregationplaner.shared.generated.resources.import_label_slots
import congregationplaner.shared.generated.resources.import_label_speakers
import congregationplaner.shared.generated.resources.import_label_talks
import congregationplaner.shared.generated.resources.import_report
import congregationplaner.shared.generated.resources.import_row
import congregationplaner.shared.generated.resources.import_source_schedule
import congregationplaner.shared.generated.resources.import_source_speakers
import congregationplaner.shared.generated.resources.import_source_week_events
import congregationplaner.shared.generated.resources.import_source_with_file
import congregationplaner.shared.generated.resources.import_summary
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.testing.FakeCongregationMetadataRepository
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.permission.EventTypePolicy
import de.geosphere.congregationplaner.event.domain.usecase.SaveEventTypeUseCase
import de.geosphere.congregationplaner.event.testing.FakeEventTypeRepository
import de.geosphere.congregationplaner.importer.data.UnavailableImportFileSource
import de.geosphere.congregationplaner.importer.domain.model.ImportError
import de.geosphere.congregationplaner.importer.domain.model.ImportReport
import de.geosphere.congregationplaner.importer.domain.model.ImportRow
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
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
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PrepareImportUseCaseTest {
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val weekEvents = FakeWeekEventRepository(listOf(WeekEvent("e9", "Kreiskongress", cancelsTalk = true)))
    private val eventTypes = FakeEventTypeRepository()
    private val catalog = FakeTalkCatalogRepository(listOf(Talk(12, "Zwölf")))
    private val schedule = FakeTalkScheduleRepository()
    private val directory = FakeExternalSpeakerDirectoryRepository()
    private val planning = TalkSchedulePermissionPolicy()
    private val reference = TalkReferenceDataPolicy()
    private val meta =
        CongregationMetadata(id = testCongregation.congregationId, weekendMeetingTime = LocalTime(10, 15))

    private fun prepare(congregations: List<CongregationMetadata> = listOf(meta)) = PrepareImportUseCase(
        weekEvents,
        eventTypes,
        SaveEventTypeUseCase(eventTypes, EventTypePolicy()),
        catalog,
        ObserveExternalDirectoryUseCase(directory),
        schedule,
        FakeCongregationMetadataRepository(congregations),
        ImportReferenceDataUseCase(SaveWeekEventUseCase(weekEvents, reference), SaveTalkUseCase(catalog, reference)),
        ImportSpeakerDirectoryUseCase(
            SaveExternalCircuitUseCase(directory, planning),
            SaveExternalCongregationUseCase(directory, planning),
            SaveVisitingSpeakerUseCase(directory, planning),
        ),
        ImportTalkScheduleUseCase(SaveTalkSlotUseCase(schedule, planning)),
    )

    private val scheduleTable = ImportTable(
        emptyList(),
        listOf(
            ImportRow(2, mapOf("Datum" to "44927", "ID_Wochenereignis" to "5", "Ereignis" to "kreiskongress")),
            ImportRow(3, mapOf("Datum" to "44934")),
        ),
    )

    @Test
    fun `schedule uses the meeting time of the year and maps the event type by name`() = runBlocking {
        eventTypes.types.value = listOf(EventType("e9", "Kreiskongress", cancelsTalk = true))
        val prepared = prepare()(planner, ImportSource.SCHEDULE, scheduleTable).getOrThrow()
        assertEquals(listOf(0, 2), prepared.summaries.map { it.create })

        val report = prepared.run()

        assertEquals(2, report.created)
        assertTrue(eventTypes.savedTypes.isEmpty())
        val first = schedule.savedSlots.first()
        assertEquals(LocalDate(2023, 1, 1), first.date)
        assertEquals(LocalTime(10, 15), first.time)
        assertEquals(TalkSlot(first.date, first.time, "e9", "Kreiskongress", talkCancelled = true), first)
    }

    @Test
    fun `schedule preview compares with the server when the cache is incomplete`() = runBlocking {
        prepare()(planner, ImportSource.SCHEDULE, scheduleTable).getOrThrow().run()
        schedule.serverSlots = schedule.savedSlots.toList()
        schedule.slots.value = emptyList()

        val prepared = prepare()(planner, ImportSource.SCHEDULE, scheduleTable).getOrThrow()

        assertEquals(0, prepared.summaries.single { it.label == Res.string.import_label_slots }.create)
    }

    @Test
    fun `schedule creates missing event types and links the slots to them`() = runBlocking {
        val prepared = prepare()(planner, ImportSource.SCHEDULE, scheduleTable).getOrThrow()
        assertEquals(Res.string.import_label_event_types, prepared.summaries.first().label)
        assertEquals(listOf(1, 2), prepared.summaries.map { it.create })
        assertTrue(prepared.errors.isEmpty())
        assertTrue(eventTypes.savedTypes.isEmpty())

        val report = prepared.run()

        assertEquals(3, report.created)
        assertEquals(listOf(EventType("type-1", "kreiskongress", cancelsTalk = true)), eventTypes.savedTypes)
        assertEquals("type-1", schedule.savedSlots.first().weekEventId)
    }

    @Test
    fun `schedule fails without the meeting data of the congregation`() = runBlocking {
        val result = prepare(emptyList())(planner, ImportSource.SCHEDULE, scheduleTable)
        assertTrue(result.isFailure)
    }

    @Test
    fun `talk catalog preview counts creates and skips`() = runBlocking {
        val table = ImportTable(
            emptyList(),
            listOf(
                ImportRow(2, mapOf("Nummer" to "12", "Titel" to "Zwölf", "Aktiv" to "1")),
                ImportRow(3, mapOf("Nummer" to "13", "Titel" to "Dreizehn", "Aktiv" to "0")),
            ),
        )
        val prepared = prepare()(planner, ImportSource.TALK_CATALOG, table, testCongregation.country).getOrThrow()
        val summary = prepared.summaries.single()
        assertEquals(1, summary.create)
        assertEquals(1, summary.skip)
        assertEquals(
            UiText(Res.string.import_summary, listOf(UiText(Res.string.import_label_talks), 1, 0, 1)),
            summary.description,
        )
    }

    private val admin = AppUser(uid = "a", approved = true, isGlobalAdmin = true)

    @Test
    fun `week events preview reuses an existing event and writes new ones`() = runBlocking {
        val table = ImportTable(
            emptyList(),
            listOf(
                ImportRow(2, mapOf("ID_Wochenereignis" to "5", "Ereignis" to "Kreiskongress")),
                ImportRow(3, mapOf("ID_Wochenereignis" to "6", "Ereignis" to "Dienstwoche")),
            ),
        )
        val prepared = prepare()(admin, ImportSource.WEEK_EVENTS, table, testCongregation.country).getOrThrow()
        assertEquals(PlanSummary(Res.string.import_source_week_events, 1, 0, 1), prepared.summaries.single())

        prepared.run()

        assertEquals(listOf("Dienstwoche"), weekEvents.savedEvents.map { it.name })
        assertEquals(listOf(testCongregation.country), weekEvents.countries.distinct())
    }

    @Test
    fun `reference data needs a target country`() = runBlocking {
        val table = ImportTable(emptyList(), emptyList())

        listOf(ImportSource.WEEK_EVENTS, ImportSource.TALK_CATALOG).forEach { source ->
            assertIs<MissingImportCountryException>(prepare()(admin, source, table).exceptionOrNull())
        }
    }

    @Test
    fun `speaker list preview counts circuits congregations and speakers and writes them`() = runBlocking {
        val row = mapOf(
            "ID_Kreis" to "7",
            "tblKreis_Name" to "Nord",
            "ID_Versammlung" to "20",
            "tblVersammlung_Name" to "Musterstadt",
            "ID_Redner" to "5",
            "Nachname" to "Berg",
            "Nummer" to "12",
        )
        val prepared = prepare()(planner, ImportSource.SPEAKERS, ImportTable(emptyList(), listOf(ImportRow(2, row))))
            .getOrThrow()
        assertEquals(
            listOf(
                Res.string.import_label_circuits,
                Res.string.import_label_congregations,
                Res.string.import_label_speakers,
            ),
            prepared.summaries.map { it.label },
        )

        val report = prepared.run()

        assertEquals(3, report.created)
        assertEquals(listOf("5"), directory.speakers.value.map { it.id })
    }

    @Test
    fun `an unavailable file source and the plan texts describe themselves`() = runBlocking {
        assertTrue(!UnavailableImportFileSource.isAvailable)
        assertTrue(UnavailableImportFileSource.pickTable("x").isFailure)
        val broken = UiText(Res.string.import_invalid_row)
        assertEquals(UiText(Res.string.import_row, listOf(4, broken)), ImportError(4, broken).description)
        assertEquals(broken, ImportError(0, broken).description)
        assertEquals(
            UiText(Res.string.import_report, listOf(1, 2, 3, 1)),
            ImportReport(1, 2, 3, listOf(broken)).description,
        )
    }

    @Test
    fun `import buttons show the file name only for the admin sources`() {
        assertEquals(UiText(Res.string.import_source_speakers), ImportSource.SPEAKERS.buttonLabel)
        assertEquals(UiText(Res.string.import_source_schedule), ImportSource.SCHEDULE.buttonLabel)
        val weekEvents = UiText(Res.string.import_source_week_events)
        assertEquals(
            UiText(Res.string.import_source_with_file, listOf(weekEvents, "tblWochenereignis.xlsx")),
            ImportSource.WEEK_EVENTS.buttonLabel,
        )
    }
}
