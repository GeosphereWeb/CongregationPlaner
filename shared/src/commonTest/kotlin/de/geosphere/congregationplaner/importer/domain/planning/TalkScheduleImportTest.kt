package de.geosphere.congregationplaner.importer.domain.planning

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_unknown_week_event
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.importer.domain.model.ImportKind
import de.geosphere.congregationplaner.importer.domain.model.ImportRow
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import de.geosphere.congregationplaner.importer.domain.model.PlanEntry
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.talkHistoryOf
import de.geosphere.congregationplaner.talk.domain.usecase.checked
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TalkScheduleImportTest {
    private val sunday = LocalDate(2023, 1, 1) // serial 44927
    private val time = LocalTime(9, 30)
    private val berg = VisitingSpeaker("5", "20", "Berg", "Lea", talkNumbers = listOf(12))
    private val congregation = ExternalCongregation("20", "7", "Musterstadt")
    private val directory = ExternalDirectory(listOf(ExternalCircuit("7", "Nord")), listOf(congregation), listOf(berg))
    private val kongress = EventType("e2", "Kreiskongress", cancelsTalk = true)

    private fun context(existing: List<TalkSlot> = emptyList()) = ScheduleImportContext(
        existingSlots = existing,
        catalog = listOf(Talk(12, "Zwölf"), Talk(45, "Fünfundvierzig")),
        eventTypes = listOf(kongress),
        eventTypeIdBySourceId = mapOf("2" to "e2"),
        directory = directory,
        timeFor = { time },
    )

    private fun row(number: Int, vararg cells: Pair<String, String>) = ImportRow(number, cells.toMap())

    private fun table(vararg rows: ImportRow) = ImportTable(emptyList(), rows.toList())

    private fun full(
        number: Int = 2,
        serial: String = "44927",
        speaker: String = "5",
        talk: String = "12",
        event: String = "",
        title: String = "",
    ) = row(
        number,
        "Datum" to serial,
        "ID_Wochenereignis" to event,
        "ID_Redner" to speaker,
        "Nachname" to "Berg",
        "Vorname" to "Lea",
        "ID_Versammlung" to "20",
        "Name" to "Musterstadt",
        "Nummer" to talk,
        "Titel" to title,
        "rednerIstInformiert" to "1",
    )

    @Test
    fun rowWithKnownSpeakerAndTalkBecomesAConfirmedSlot() {
        val slot = planTalkSchedule(table(full()), context()).slots.entries.single()
        assertEquals(ImportKind.CREATE, slot.kind)
        assertEquals(
            TalkSlot(
                date = sunday,
                time = time,
                talkNumber = 12,
                talkTitle = "Zwölf",
                externalSpeakerId = "5",
                speakerLastName = "Berg",
                speakerFirstName = "Lea",
                speakerCongregation = "Musterstadt",
                confirmed = true,
            ),
            slot.item,
        )
    }

    @Test
    fun eventSetsNameAndCancelFlagAndRowWithoutSpeakerIsAnEmptySlot() {
        val empty = row(2, "Datum" to "44927", "ID_Wochenereignis" to "2", "Ereignis" to "Kreiskongress")
        val slot = planTalkSchedule(table(empty), context()).slots.entries.single().item
        assertEquals(TalkSlot(sunday, time, "e2", "Kreiskongress", talkCancelled = true), slot)
    }

    @Test
    fun speakerNotInTheDirectoryIsKeptByNameOnly() {
        val result = planTalkSchedule(table(full(speaker = "99", talk = "45")), context())
        val slot = result.slots.entries.single().item

        assertNull(slot.externalSpeakerId)
        assertEquals("Berg, Lea (Musterstadt)", slot.freeSpeakerName)
        assertEquals(45, slot.talkNumber)
        assertTrue(slot.checked().isSuccess)
        assertEquals(listOf(2), result.warnings.map { it.row })
        assertEquals(emptyList(), result.slots.errors)
    }

    @Test
    fun talkNotInTheCatalogIsKeptByTitleOnly() {
        val result = planTalkSchedule(table(full(talk = "999", title = "Alter Vortrag")), context())
        val slot = result.slots.entries.single().item

        assertNull(slot.talkNumber)
        assertEquals("Alter Vortrag", slot.talkTitle)
        assertTrue(slot.checked().isSuccess)
        assertEquals("5", slot.externalSpeakerId)
        assertEquals(listOf(2), result.warnings.map { it.row })
        assertEquals(emptyList(), result.slots.errors)
    }

    @Test
    fun knownTalkKeepsTheTitleOfTheCatalog() {
        val slot = planTalkSchedule(table(full(title = "Alter Titel")), context()).slots.entries.single().item
        assertEquals("Zwölf", slot.talkTitle)
    }

    @Test
    fun invalidRowsAreReportedAndDoNotStopTheImport() {
        val unknownTalk = row(5, "Datum" to "44934", "Nummer" to "999")
        val unknownSpeaker = row(6, "Datum" to "44941", "ID_Redner" to "77")
        val result = planTalkSchedule(
            table(row(2, "Datum" to "abc"), full(3), row(4, "Datum" to "44927"), unknownTalk, unknownSpeaker),
            context(),
        )
        assertEquals(listOf(2, 4, 5, 6), result.slots.errors.map { it.row })
        assertEquals(
            listOf(sunday, LocalDate(2023, 1, 8), LocalDate(2023, 1, 15)),
            result.slots.entries.map { it.item.date },
        )
    }

    @Test
    fun onlyEmptyExistingSlotsAreFilledAndKeepTheirTime() {
        val emptySlot = TalkSlot(sunday, LocalTime(11, 0), note = "n")
        val planned = TalkSlot(LocalDate(2023, 1, 8), time, talkNumber = 45, talkTitle = "Fünfundvierzig")
        val rows = table(full(), full(serial = "44934"))
        val entries = planTalkSchedule(rows, context(listOf(emptySlot, planned))).slots.entries
        assertEquals(ImportKind.UPDATE, entries[0].kind)
        assertEquals(LocalTime(11, 0), entries[0].item.time)
        assertEquals("n", entries[0].item.note)
        assertEquals(12, entries[0].item.talkNumber)
        assertEquals(PlanEntry(planned, ImportKind.SKIP), entries[1])
    }

    @Test
    fun secondRunChangesNothing() {
        val first = planTalkSchedule(table(full()), context()).slots.entries.map { it.item }
        val second = planTalkSchedule(table(full()), context(first)).slots
        assertEquals(listOf(ImportKind.SKIP), second.entries.map { it.kind })
    }

    @Test
    fun historyFollowsFromImportedSlotsWithSpeakerAndWithoutCancelledTalks() {
        val slots = planTalkSchedule(
            table(full(), full(serial = "44934", event = "2"), full(serial = "44941")),
            context(),
        ).slots.entries.map { it.item }

        val entry = talkHistoryOf(slots).single()

        assertEquals(12, entry.talkNumber)
        assertEquals(listOf(sunday, LocalDate(2023, 1, 15)), entry.heldOn)
        assertEquals("Berg, Lea (Musterstadt)", entry.speakers[sunday])
        assertNull(entry.speakers[LocalDate(2023, 1, 8)])
    }

    @Test
    fun secondRunSkipsSlotsWithFreeEntriesOnly() {
        val rows = table(full(speaker = "99", talk = "999", title = "Alter Vortrag"))
        val saved = planTalkSchedule(rows, context()).slots.entries.map { it.item }

        val again = planTalkSchedule(rows, context(saved))

        assertEquals(listOf(ImportKind.SKIP), again.slots.entries.map { it.kind })
    }

    @Test
    fun `missing event types are planned once per name and known names are mapped`() {
        val rows = table(
            row(2, "ID_Wochenereignis" to "2", "Ereignis" to "kreiskongress"),
            row(3, "ID_Wochenereignis" to "3", "Ereignis" to "Zweigbesuch"),
            row(4, "ID_Wochenereignis" to "3", "Ereignis" to "zweigbesuch"),
            row(5, "ID_Wochenereignis" to "4", "Ereignis" to "Dienstwoche"),
            row(6, "Ereignis" to "Ohne ID"),
        )

        val plan = planScheduleEventTypes(rows, listOf(kongress))

        assertEquals(
            listOf(EventType(name = "Zweigbesuch", cancelsTalk = true), EventType(name = "Dienstwoche")),
            plan.entries.map { it.item },
        )
        assertTrue(plan.entries.all { it.kind == ImportKind.CREATE })
        assertEquals(mapOf("2" to "e2"), eventTypeIdsBySource(rows, listOf(kongress)))
    }

    @Test
    fun anUnknownWeekEventWithNameIsReported() {
        val unknown = row(2, "Datum" to "44927", "ID_Wochenereignis" to "9", "Ereignis" to "Sondertag")
        val result = planTalkSchedule(table(unknown), context())

        assertEquals(
            listOf(UiText(Res.string.import_unknown_week_event, listOf("Sondertag"))),
            result.slots.errors.map { it.message },
        )
    }
}
