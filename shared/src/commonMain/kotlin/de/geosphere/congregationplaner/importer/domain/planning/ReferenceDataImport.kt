package de.geosphere.congregationplaner.importer.domain.planning

import de.geosphere.congregationplaner.importer.domain.model.ImportError
import de.geosphere.congregationplaner.importer.domain.model.ImportKind
import de.geosphere.congregationplaner.importer.domain.model.ImportPlan
import de.geosphere.congregationplaner.importer.domain.model.ImportRow
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import de.geosphere.congregationplaner.importer.domain.model.PlanEntry
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.TalkVersionProblem
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.talk.domain.model.sortedByStart
import de.geosphere.congregationplaner.talk.domain.model.validateTalkVersions
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

private const val EVENT_ID_COLUMN = "ID_Wochenereignis"
private const val EVENT_NAME_COLUMN = "Ereignis"
private const val TALK_NUMBER_COLUMN = "Nummer"
private const val TALK_TITLE_COLUMN = "Titel"
private const val TALK_VALID_FROM_COLUMN = "Gültig ab"
private const val TALK_VALID_TO_COLUMN = "Gültig bis"

// Column of the old Access export; "false" there withdraws the talk from the import day on.
private const val TALK_ACTIVE_COLUMN = "Aktiv"
private val INACTIVE_VALUES = setOf("false", "0", "falsch")

// Source events after which the talk is dropped (decided in the import plan); all others keep it.
internal val EVENTS_CANCELLING_TALK = setOf(
    "Kreiskongress",
    "Regionaler Kongress",
    "Besondere Zusammenkunft",
    "Zweigbesuch",
)

/** The plan for the week events plus the mapping source ID -> target ID the schedule import needs. */
data class WeekEventImport(val plan: ImportPlan<WeekEvent>, val idBySourceId: Map<String, String>)

/**
 * Maps `tblWochenereignis`. Rows without a name (the source's "no event") are skipped silently. An existing event with
 * the same name is reused instead of duplicated; an existing one with the same ID is updated if it differs.
 */
fun planWeekEvents(table: ImportTable, existing: List<WeekEvent>): WeekEventImport {
    val entries = mutableListOf<PlanEntry<WeekEvent>>()
    val errors = mutableListOf<ImportError>()
    val idBySourceId = mutableMapOf<String, String>()
    for (row in table.rows) {
        val sourceId = row.text(EVENT_ID_COLUMN)
        val name = row.text(EVENT_NAME_COLUMN) ?: continue
        when {
            sourceId == null -> errors += ImportError(row.number, "Wochenereignis ohne ID")
            name.length > TalkSlot.MAX_WEEK_EVENT_NAME_LENGTH ->
                errors += ImportError(row.number, "Wochenereignis zu lang: $name")
            else -> {
                val sameName = existing.firstOrNull { it.name.equals(name, ignoreCase = true) }
                val wanted = WeekEvent(sourceId, name, name in EVENTS_CANCELLING_TALK)
                val sameId = existing.firstOrNull { it.id == sourceId }
                val entry = when {
                    sameName != null -> PlanEntry(sameName, ImportKind.SKIP)
                    sameId == null -> PlanEntry(wanted, ImportKind.CREATE)
                    sameId == wanted -> PlanEntry(wanted, ImportKind.SKIP)
                    else -> PlanEntry(wanted, ImportKind.UPDATE)
                }
                idBySourceId[sourceId] = entry.item.id
                entries += entry
            }
        }
    }
    return WeekEventImport(ImportPlan(entries, errors), idBySourceId)
}

/**
 * Maps `Export_tblVortaege` (`Nummer`, `Titel`, `Gültig ab`, `Gültig bis`) to the global talk list. Rows of one number
 * are the versions of that talk; the file is authoritative for every talk it contains, talks missing from it stay.
 * A faulty row or a faulty set of versions fails its whole talk only. A row of an old file with `Aktiv` = false and no
 * `Gültig bis` ends the day before [importDay].
 */
fun planTalkCatalog(table: ImportTable, existing: List<Talk>, importDay: LocalDate): ImportPlan<Talk> {
    val errors = mutableListOf<ImportError>()
    val failed = mutableSetOf<Int>()
    val rowsByNumber = linkedMapOf<Int, MutableList<Pair<Int, TalkVersion>>>()
    for (row in table.rows) {
        val number = row.text(TALK_NUMBER_COLUMN)?.toDoubleOrNull()?.toInt()?.takeIf { it in 1..Talk.MAX_NUMBER }
        val version = runCatching { versionOf(row, importDay) }
        when {
            number == null -> errors += ImportError(row.number, "Ungültige Vortragsnummer")
            version.isFailure -> {
                errors += ImportError(row.number, version.exceptionOrNull()?.message ?: "Ungültige Zeile")
                failed += number
            }
            else -> rowsByNumber.getOrPut(number) { mutableListOf() } += row.number to version.getOrThrow()
        }
    }
    val entries = rowsByNumber.filterKeys { it !in failed }.mapNotNull { (number, rows) ->
        val versions = rows.map { it.second }.sortedByStart()
        val problem = validateTalkVersions(versions)
        if (problem != null) {
            errors += ImportError(rows.first().first, problem.importText(number))
            return@mapNotNull null
        }
        val wanted = Talk(number, versions)
        val current = existing.firstOrNull { it.number == number }
        val kind = when {
            current == null -> ImportKind.CREATE
            // Only the versions count: the country pause is not part of the import and stays as stored.
            current.versions.sortedByStart() == wanted.versions -> ImportKind.SKIP
            else -> ImportKind.UPDATE
        }
        PlanEntry(wanted, kind)
    }
    return ImportPlan(entries, errors.sortedBy { it.row })
}

private fun versionOf(row: ImportRow, importDay: LocalDate): TalkVersion {
    val title = row.text(TALK_TITLE_COLUMN)?.trim()
    require(!title.isNullOrEmpty() && title.length <= TalkSlot.MAX_TALK_TITLE_LENGTH) { "Ungültiger Titel" }
    val inactive = row.text(TALK_ACTIVE_COLUMN)?.trim()?.lowercase() in INACTIVE_VALUES
    val validTo = importDate(row.text(TALK_VALID_TO_COLUMN))
        ?: importDay.minus(1, DateTimeUnit.DAY).takeIf { inactive }
    return TalkVersion(title, importDate(row.text(TALK_VALID_FROM_COLUMN)), validTo)
}

private val GERMAN_DATE = Regex("""(\d{1,2})\.(\d{1,2})\.(\d{4})""")

/** A date cell: an Excel serial or text `dd.MM.yyyy`; empty is an open bound. */
private fun importDate(text: String?): LocalDate? {
    val value = text?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    value.toDoubleOrNull()?.let { serial ->
        return runCatching { excelSerialToDate(serial) }.getOrNull()
            ?: invalidDate(value)
    }
    val (day, month, year) = GERMAN_DATE.matchEntire(value)?.destructured ?: invalidDate(value)
    return runCatching { LocalDate(year.toInt(), month.toInt(), day.toInt()) }.getOrNull() ?: invalidDate(value)
}

private fun invalidDate(value: String): Nothing = throw IllegalArgumentException("Ungültiges Datum: $value")

private fun TalkVersionProblem.importText(number: Int): String = when (this) {
    TalkVersionProblem.NO_VERSIONS -> "Vortrag $number hat keinen Titel"
    TalkVersionProblem.TOO_MANY -> "Vortrag $number hat mehr als ${Talk.MAX_VERSIONS} Titel"
    TalkVersionProblem.INVALID_TITLE -> "Ungültiger Titel bei Vortrag $number"
    TalkVersionProblem.END_BEFORE_START -> "Bei Vortrag $number liegt „Gültig bis“ vor „Gültig ab“"
    TalkVersionProblem.OVERLAP -> "Die Zeiträume von Vortrag $number überschneiden sich"
}
