package de.geosphere.congregationplaner.home.presentation

import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeTextsTest {
    @Test
    fun `the talk section names the helper role`() {
        assertEquals("Als Vortragsplaner", talkSectionLabel(asHelper = false))
        assertEquals("Als Vortragsplanungs-Helfer", talkSectionLabel(asHelper = true))
    }

    @Test
    fun `event dates name a day a range within a month or a range across months`() {
        fun event(start: LocalDate, end: LocalDate = start) = HomeEvent("K", start, end)

        assertEquals("Fr, 11. Juni", eventDatesText(event(LocalDate(2027, 6, 11))))
        assertEquals("11.–13. Juni", eventDatesText(event(LocalDate(2027, 6, 11), LocalDate(2027, 6, 13))))
        assertEquals("30. Mai – 2. Juni", eventDatesText(event(LocalDate(2027, 5, 30), LocalDate(2027, 6, 2))))
        assertEquals(
            "30. Dezember – 2. Januar",
            eventDatesText(event(LocalDate(2027, 12, 30), LocalDate(2028, 1, 2))),
        )
    }

    @Test
    fun `a tap on a schedule event opens the weekend planning and on a special event its management`() {
        val slot = HomeEvent("Kreiskongress", LocalDate(2027, 6, 11), fromSchedule = true)
        val special = HomeEvent("Dienst", LocalDate(2027, 6, 11))
        val all = CongregationSection.entries

        assertEquals(HomeEventTarget.ScheduleDate(slot.startDate), homeEventTarget(slot, all))
        assertEquals(HomeEventTarget.Section(CongregationSection.SPECIAL_EVENTS), homeEventTarget(special, all))
        assertNull(homeEventTarget(slot, emptyList()))
        assertNull(homeEventTarget(special, listOf(CongregationSection.WEEKEND_TALKS)))
    }

    @Test
    fun `the next talk gets the informed badge only once the speaker is informed`() {
        val slot = TalkSlot(LocalDate(2026, 11, 22), LocalTime(17, 30))

        assertNull(nextTalkInformedBadge(slot))
        assertEquals("Informiert", nextTalkInformedBadge(slot.copy(confirmed = true)))
    }

    @Test
    fun `the next badge disappears once the speaker is informed`() {
        val slot = TalkSlot(LocalDate(2026, 11, 22), LocalTime(17, 30))

        assertEquals("Nächster", nextTalkBadge(slot))
        assertNull(nextTalkBadge(slot.copy(confirmed = true)))
    }

    @Test
    fun `the next talk shows its number with the title on the next line`() {
        val slot = TalkSlot(LocalDate(2026, 11, 22), LocalTime(17, 30))

        assertEquals("Noch nicht geplant", nextTalkText(slot))
        assertEquals("Vortrag Nr. 73", nextTalkText(slot.copy(talkNumber = 73)))
        assertEquals(
            "Vortrag Nr. 73\nEin weises Herz",
            nextTalkText(slot.copy(talkNumber = 73, talkTitle = "Ein weises Herz")),
        )
    }

    @Test
    fun `the open weekends title names the year and the state`() {
        val date = LocalDate(2026, 11, 15)
        assertEquals("2027: Noch keine Termine angelegt", openWeekendsTitle(TalkYearSummary(2027)))
        assertEquals("2026: Alles geplant", openWeekendsTitle(TalkYearSummary(2026, hasSlots = true)))
        assertEquals("2026: 1 Wochenende noch offen", openWeekendsTitle(TalkYearSummary(2026, listOf(date), true)))
        assertEquals(
            "2026: 2 Wochenenden noch offen",
            openWeekendsTitle(TalkYearSummary(2026, listOf(date, date), true)),
        )
    }

    @Test
    fun `a year card jumps to its first gap or to the start of another year`() {
        val today = LocalDate(2026, 12, 3)
        val gap = LocalDate(2027, 3, 7)
        assertEquals(gap, TalkYearSummary(2027, listOf(gap), true).scheduleTarget(today))
        assertEquals(LocalDate(2027, 1, 1), TalkYearSummary(2027, hasSlots = true).scheduleTarget(today))
        assertNull(TalkYearSummary(2026, hasSlots = true).scheduleTarget(today))
    }
}
