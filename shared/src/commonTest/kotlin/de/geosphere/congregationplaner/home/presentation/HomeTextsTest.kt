package de.geosphere.congregationplaner.home.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.home_as_talk_helper
import congregationplaner.shared.generated.resources.home_as_talk_planner
import congregationplaner.shared.generated.resources.home_badge_informed
import congregationplaner.shared.generated.resources.home_badge_next
import congregationplaner.shared.generated.resources.home_next_gap
import congregationplaner.shared.generated.resources.home_not_planned
import congregationplaner.shared.generated.resources.home_talk_number
import congregationplaner.shared.generated.resources.home_year_all_planned
import congregationplaner.shared.generated.resources.home_year_no_dates
import congregationplaner.shared.generated.resources.home_year_one_open
import congregationplaner.shared.generated.resources.home_year_open
import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.germanDates
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeTextsTest {
    @Test
    fun `the talk section names the helper role`() {
        assertEquals(Res.string.home_as_talk_planner, talkSectionLabel(asHelper = false))
        assertEquals(Res.string.home_as_talk_helper, talkSectionLabel(asHelper = true))
    }

    @Test
    fun `event dates name a day a range within a month or a range across months`() {
        fun event(start: LocalDate, end: LocalDate = start) = HomeEvent("K", start, end)

        assertEquals("Fr, 11. Juni", eventDatesText(event(LocalDate(2027, 6, 11)), germanDates))
        assertEquals("11.–13. Juni", eventDatesText(event(LocalDate(2027, 6, 11), LocalDate(2027, 6, 13)), germanDates))
        assertEquals(
            "30. Mai – 2. Juni",
            eventDatesText(event(LocalDate(2027, 5, 30), LocalDate(2027, 6, 2)), germanDates),
        )
        assertEquals(
            "30. Dezember – 2. Januar",
            eventDatesText(event(LocalDate(2027, 12, 30), LocalDate(2028, 1, 2)), germanDates),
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
        assertEquals(UiText(Res.string.home_badge_informed), nextTalkInformedBadge(slot.copy(confirmed = true)))
    }

    @Test
    fun `the next badge disappears once the speaker is informed`() {
        val slot = TalkSlot(LocalDate(2026, 11, 22), LocalTime(17, 30))

        assertEquals(UiText(Res.string.home_badge_next), nextTalkBadge(slot))
        assertNull(nextTalkBadge(slot.copy(confirmed = true)))
    }

    @Test
    fun `the next talk shows its number with the title on the next line`() {
        val slot = TalkSlot(LocalDate(2026, 11, 22), LocalTime(17, 30))

        assertEquals(UiText(Res.string.home_not_planned) to null, nextTalkText(slot))
        val number = UiText(Res.string.home_talk_number, listOf(73))
        assertEquals(number to null, nextTalkText(slot.copy(talkNumber = 73)))
        assertEquals(
            number to "Ein weises Herz",
            nextTalkText(slot.copy(talkNumber = 73, talkTitle = "Ein weises Herz")),
        )
    }

    @Test
    fun `a talk entered by hand shows its title although it has no number`() {
        val slot = TalkSlot(LocalDate(2026, 11, 22), LocalTime(17, 30), talkTitle = "Ein weises Herz")

        assertEquals(rawText("Ein weises Herz") to null, nextTalkText(slot))
    }

    @Test
    fun `the title of the next talk goes on its own line`() {
        assertEquals("Vortrag Nr. 73", nextTalkBody("Vortrag Nr. 73", null))
        assertEquals("Vortrag Nr. 73\nEin weises Herz", nextTalkBody("Vortrag Nr. 73", "Ein weises Herz"))
    }

    @Test
    fun `the open weekends title names the year and the state`() {
        val date = LocalDate(2026, 11, 15)
        assertEquals(UiText(Res.string.home_year_no_dates, listOf(2027)), openWeekendsTitle(TalkYearSummary(2027)))
        assertEquals(
            UiText(Res.string.home_year_all_planned, listOf(2026)),
            openWeekendsTitle(TalkYearSummary(2026, hasSlots = true)),
        )
        assertEquals(
            UiText(Res.string.home_year_one_open, listOf(2026)),
            openWeekendsTitle(TalkYearSummary(2026, listOf(date), true)),
        )
        assertEquals(
            UiText(Res.string.home_year_open, listOf(2026, 2)),
            openWeekendsTitle(TalkYearSummary(2026, listOf(date, date), true)),
        )
    }

    @Test
    fun `the next gap is named with the short weekday`() {
        assertEquals(
            UiText(Res.string.home_next_gap, listOf("So, 15. November")),
            openWeekendsDetails(listOf(LocalDate(2026, 11, 15)), germanDates),
        )
        assertNull(openWeekendsDetails(emptyList(), germanDates))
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
