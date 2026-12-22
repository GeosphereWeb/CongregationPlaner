package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuildTalkCalendarFileUseCaseTest {
    private val build = BuildTalkCalendarFileUseCase()
    private val stamp = LocalDate(2026, 12, 20)
    private val congregation = CongregationMetadata(
        id = "cong1",
        name = "Musterstadt",
        hallAddress = "Hauptstr. 1, 12345 Musterstadt",
    )
    private val winterSlot = TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0), talkNumber = 12, talkTitle = "Titel")

    private fun lines(content: String): List<String> = content.replace("\r\n ", "").split("\r\n")

    @Test
    fun writesStartInUtcForWinterDate() {
        val lines = lines(build(winterSlot, congregation, stamp).content)

        assertTrue("DTSTART:20270117T090000Z" in lines)
        assertTrue("DTEND:20270117T093000Z" in lines)
    }

    @Test
    fun writesStartInUtcForSummerDate() {
        val slot = winterSlot.copy(date = LocalDate(2027, 7, 18))

        val lines = lines(build(slot, congregation, stamp).content)

        assertTrue("DTSTART:20270718T080000Z" in lines)
        assertTrue("DTEND:20270718T083000Z" in lines)
    }

    @Test
    fun fillsSummaryDescriptionLocationAndAlarm() {
        val file = build(winterSlot, congregation, stamp)
        val lines = lines(file.content)

        assertEquals("Vortrag-2027-01-17.ics", file.fileName)
        assertEquals("BEGIN:VCALENDAR", lines.first())
        assertTrue(file.content.endsWith("END:VCALENDAR\r\n"))
        assertTrue("UID:cong1-2027-01-17@congregationplaner" in lines)
        assertTrue("DTSTAMP:20261220T000000Z" in lines)
        assertTrue("SUMMARY:Öffentlicher Vortrag – Musterstadt" in lines)
        assertTrue("DESCRIPTION:Nr. 12 – Titel" in lines)
        assertTrue("LOCATION:Hauptstr. 1\\, 12345 Musterstadt" in lines)
        assertTrue("TRIGGER:-P1D" in lines)
        assertFalse(file.content.replace("\r\n", "").contains('\n'))
    }

    @Test
    fun omitsEmptyOptionalFields() {
        val slot = TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0))

        val lines = lines(build(slot, null, stamp).content)
        val event = lines.takeWhile { it != "BEGIN:VALARM" }

        assertTrue("SUMMARY:Öffentlicher Vortrag" in lines)
        assertTrue("UID:congregation-2027-01-17@congregationplaner" in lines)
        assertTrue(event.none { it.startsWith("DESCRIPTION:") })
        assertTrue(lines.none { it.startsWith("LOCATION:") })
        val blankAddress = build(winterSlot, congregation.copy(hallAddress = " "), stamp).content
        assertTrue(lines(blankAddress).none { it.startsWith("LOCATION:") })
    }

    @Test
    fun escapesSpecialCharacters() {
        val slot = winterSlot.copy(talkNumber = null, talkTitle = "a;b,c\\d\ne")

        val lines = lines(build(slot, congregation, stamp).content)

        assertTrue("DESCRIPTION:a\\;b\\,c\\\\d\\ne" in lines)
    }

    @Test
    fun foldsLongUtf8LinesWithoutSplittingCharacters() {
        val address = "ä".repeat(120)

        val content = build(winterSlot, congregation.copy(hallAddress = address), stamp).content
        val physical = content.removeSuffix("\r\n").split("\r\n")

        assertTrue(physical.all { it.encodeToByteArray().size <= 75 })
        assertTrue(physical.any { it.startsWith(" ä") })
        assertTrue("LOCATION:$address" in lines(content))
    }
}
