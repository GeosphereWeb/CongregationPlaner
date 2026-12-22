package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.talk.domain.model.CalendarFile
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.talkLabel
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val SUMMARY = "Öffentlicher Vortrag"
private const val MAX_LINE_OCTETS = 75
private const val CONTINUATION_BYTE_MASK = 0xC0
private const val CONTINUATION_BYTE = 0x80
private val TALK_DURATION = 30.minutes
private val CONGREGATION_ZONE = TimeZone.of("Europe/Berlin")

/**
 * Der Kalendertermin (RFC 5545) für den Redner eines Termins: Titel mit Versammlungsname, Vortrag als Beschreibung,
 * 30 Minuten, Erinnerung einen Tag vorher und die Saaladresse als Ort. Die UID je Versammlung und Termin sorgt dafür,
 * dass ein erneutes Senden denselben Termin meint. [stamp] ist der Tag, an dem die Datei entsteht (`DTSTAMP`).
 */
@Inject
class BuildTalkCalendarFileUseCase {
    operator fun invoke(slot: TalkSlot, congregation: CongregationMetadata?, stamp: LocalDate): CalendarFile {
        val name = congregation?.name?.trim().orEmpty()
        val summary = if (name.isEmpty()) SUMMARY else "$SUMMARY – $name"
        val start = LocalDateTime(slot.date, slot.time).toInstant(CONGREGATION_ZONE)
        val lines = buildList {
            add("BEGIN:VCALENDAR")
            add("VERSION:2.0")
            add("PRODID:-//CongregationPlaner//DE")
            add("METHOD:PUBLISH")
            add("BEGIN:VEVENT")
            add("UID:${congregation?.id?.ifBlank { null } ?: "congregation"}-${slot.id}@congregationplaner")
            add("DTSTAMP:${stamp.compact()}T000000Z")
            add("DTSTART:${start.utc()}")
            add("DTEND:${(start + TALK_DURATION).utc()}")
            add("SUMMARY:${escape(summary)}")
            slot.talkLabel()?.let { add("DESCRIPTION:${escape(it)}") }
            congregation?.hallAddress?.trim()?.takeIf { it.isNotEmpty() }?.let { add("LOCATION:${escape(it)}") }
            add("BEGIN:VALARM")
            add("ACTION:DISPLAY")
            add("DESCRIPTION:${escape(summary)}")
            add("TRIGGER:-P1D")
            add("END:VALARM")
            add("END:VEVENT")
            add("END:VCALENDAR")
        }
        return CalendarFile("Vortrag-${slot.date}.ics", lines.joinToString("") { fold(it) + "\r\n" })
    }
}

private fun LocalDate.compact(): String = "$year${month.number.pad()}${day.pad()}"

private fun Instant.utc(): String {
    val time = toLocalDateTime(TimeZone.UTC)
    return "${time.date.compact()}T${time.hour.pad()}${time.minute.pad()}${time.second.pad()}Z"
}

private fun Int.pad(): String = toString().padStart(2, '0')

private fun escape(text: String): String = text
    .replace("\\", "\\\\")
    .replace(";", "\\;")
    .replace(",", "\\,")
    .replace("\r\n", "\\n")
    .replace("\n", "\\n")

/** Zeilen über 75 Oktetten umbrechen; Folgezeilen beginnen mit einem Leerzeichen, kein UTF-8-Zeichen wird geteilt. */
private fun fold(line: String): String {
    val bytes = line.encodeToByteArray()
    if (bytes.size <= MAX_LINE_OCTETS) return line
    val parts = mutableListOf<String>()
    var start = 0
    var limit = MAX_LINE_OCTETS
    while (start < bytes.size) {
        var end = minOf(start + limit, bytes.size)
        while (end < bytes.size && bytes[end].toInt() and CONTINUATION_BYTE_MASK == CONTINUATION_BYTE) end--
        parts += bytes.decodeToString(start, end)
        start = end
        limit = MAX_LINE_OCTETS - 1 // room for the leading space
    }
    return parts.joinToString("\r\n ")
}
