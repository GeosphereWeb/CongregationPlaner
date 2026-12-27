package de.geosphere.congregationplaner.importer.domain.planning

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_talk_overlap
import de.geosphere.congregationplaner.importer.domain.model.ImportError
import de.geosphere.congregationplaner.importer.domain.model.ImportKind
import de.geosphere.congregationplaner.importer.domain.model.ImportRow
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import de.geosphere.congregationplaner.importer.domain.model.PlanEntry
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReferenceDataImportTest {
    private fun table(vararg rows: Map<String, String>) =
        ImportTable(emptyList(), rows.mapIndexed { i, cells -> ImportRow(i + 2, cells) })

    private fun event(id: String, name: String) = mapOf("ID_Wochenereignis" to id, "Ereignis" to name)

    private fun talk(number: String, title: String, from: String = "", to: String = "") =
        mapOf("Nummer" to number, "Titel" to title, "Gültig ab" to from, "Gültig bis" to to).filterValues {
            it.isNotEmpty()
        }

    @Test
    fun nameLessEventIsSkippedAndCancellingFlagFollowsTheName() {
        val rows = table(event("1", ""), event("2", "Kreiskongress"), event("3", "Dienstwoche"))
        val result = planWeekEvents(rows, emptyList())
        assertEquals(
            listOf(WeekEvent("2", "Kreiskongress", true), WeekEvent("3", "Dienstwoche", false)),
            result.plan.entries.map { it.item },
        )
        assertEquals(emptyList(), result.plan.errors)
    }

    @Test
    fun existingEventWithSameNameIsReusedAndMapped() {
        val result = planWeekEvents(table(event("5", "dienstwoche")), listOf(WeekEvent("abc", "Dienstwoche")))
        assertEquals(ImportKind.SKIP, result.plan.entries.single().kind)
        assertEquals(mapOf("5" to "abc"), result.idBySourceId)
    }

    @Test
    fun eventWithSameIdIsUpdatedWhenDifferentAndSkippedWhenEqual() {
        val changed = planWeekEvents(table(event("4", "Abendmahl x")), listOf(WeekEvent("4", "Abendmahl", true)))
        assertEquals(ImportKind.UPDATE, changed.plan.entries.single().kind)
        val same = planWeekEvents(table(event("4", "Abendmahl")), listOf(WeekEvent("4", "Abendmahl", false)))
        assertEquals(ImportKind.SKIP, same.plan.entries.single().kind)
    }

    @Test
    fun eventWithoutIdOrTooLongNameIsAnError() {
        val result = planWeekEvents(table(event("", "Foo"), event("7", "x".repeat(500))), emptyList())
        assertEquals(listOf(2, 3), result.plan.errors.map { it.row })
    }

    @Test
    fun talksAreCreatedUpdatedAndSkipped() {
        val existing = listOf(Talk(2, "Zwei"), Talk(3, "Drei alt"))
        val plan =
            planTalkCatalog(
                table(talk("1", "Eins"), talk("2", "Zwei"), talk("3", "Drei")),
                existing,
                LocalDate(2026, 12, 10),
            )
        assertEquals(
            listOf(
                PlanEntry(Talk(1, "Eins"), ImportKind.CREATE),
                PlanEntry(Talk(2, "Zwei"), ImportKind.SKIP),
                PlanEntry(Talk(3, "Drei"), ImportKind.UPDATE),
            ),
            plan.entries,
        )
    }

    @Test
    fun aPausedTalkWithTheSameVersionsIsSkipped() {
        val existing = listOf(Talk(2, "Zwei").copy(pause = TalkPause(to = LocalDate(2027, 5, 31))))

        val plan = planTalkCatalog(table(talk("2", "Zwei")), existing, LocalDate(2026, 12, 10))

        assertEquals(listOf(ImportKind.SKIP), plan.entries.map { it.kind })
    }

    @Test
    fun rowsOfOneNumberBecomeSortedVersions() {
        val plan = planTalkCatalog(
            table(talk("12", "Neu", from = "01.03.2027"), talk("12", "Alt", to = "46446")),
            emptyList(),
            LocalDate(2026, 12, 10),
        )

        val expected = Talk(
            12,
            listOf(
                TalkVersion("Alt", validTo = LocalDate(2027, 2, 28)),
                TalkVersion("Neu", validFrom = LocalDate(2027, 3, 1)),
            ),
        )
        assertEquals(listOf(PlanEntry(expected, ImportKind.CREATE)), plan.entries)
    }

    @Test
    fun textAndSerialDatesAreTheSameDay() {
        val text = planTalkCatalog(table(talk("1", "T", from = "01.03.2027")), emptyList(), LocalDate(2026, 12, 10))
        val serial = planTalkCatalog(table(talk("1", "T", from = "46447")), emptyList(), LocalDate(2026, 12, 10))

        assertEquals(LocalDate(2027, 3, 1), text.entries.single().item.versions.single().validFrom)
        assertEquals(text.entries, serial.entries)
    }

    @Test
    fun overlappingRowsFailTheirTalkOnly() {
        val plan = planTalkCatalog(
            table(talk("12", "A"), talk("13", "Gut"), talk("12", "A")),
            emptyList(),
            LocalDate(2026, 12, 10),
        )

        assertEquals(listOf(ImportError(2, UiText(Res.string.import_talk_overlap, listOf(12)))), plan.errors)
        assertEquals(listOf(Talk(13, "Gut")), plan.entries.map { it.item })
    }

    @Test
    fun eachInvalidTalkIsAnError() {
        val plan = planTalkCatalog(
            table(
                talk("1", "T", from = "01.03.2027", to = "01.02.2027"),
                talk("2", "T", from = "31.02.2027"),
                talk("0", "Null"),
                talk("abc", "x"),
                talk("5", ""),
                *Array(11) {
                    talk(
                        "6",
                        "T$it",
                        from = "${it + 1}.01.2027".padStart(10, '0'),
                        to = "${it + 1}.01.2027".padStart(10, '0'),
                    )
                },
                talk("7", "Ok"),
            ),
            emptyList(),
            LocalDate(2026, 12, 10),
        )

        assertEquals(listOf(2, 3, 4, 5, 6, 7), plan.errors.map { it.row })
        assertEquals(listOf(Talk(7, "Ok")), plan.entries.map { it.item })
    }

    @Test
    fun talksMissingFromTheFileAreKept() {
        val plan = planTalkCatalog(table(talk("1", "Eins")), listOf(Talk(14, "Vierzehn")), LocalDate(2026, 12, 10))

        assertEquals(listOf(1), plan.entries.map { it.item.number })
    }

    @Test
    fun anInactiveTalkOfTheOldFileEndsTheDayBeforeTheImport() {
        val importDay = LocalDate(2026, 12, 10)
        val rows = listOf("false", "FALSE", "0", "falsch").mapIndexed { i, active ->
            talk("${i + 1}", "T") + ("Aktiv" to active)
        } + listOf(
            talk("5", "Aktiv") + ("Aktiv" to "true"),
            talk("6", "Eigenes Ende", to = "31.01.2027") + ("Aktiv" to "false"),
        )

        val plan = planTalkCatalog(table(*rows.toTypedArray()), emptyList(), importDay)

        val ends = plan.entries.associate { it.item.number to it.item.versions.single().validTo }
        val dayBefore = LocalDate(2026, 12, 9)
        assertEquals(
            mapOf(
                1 to dayBefore,
                2 to dayBefore,
                3 to dayBefore,
                4 to dayBefore,
                5 to null,
                6 to LocalDate(2027, 1, 31),
            ),
            ends,
        )
        assertTrue(plan.errors.isEmpty())
    }
}
