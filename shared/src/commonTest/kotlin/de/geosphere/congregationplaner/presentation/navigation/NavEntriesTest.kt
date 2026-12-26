package de.geosphere.congregationplaner.presentation.navigation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.badge_open
import congregationplaner.shared.generated.resources.section_announcements
import congregationplaner.shared.generated.resources.section_event_types
import congregationplaner.shared.generated.resources.section_external_speakers
import congregationplaner.shared.generated.resources.section_general_data
import congregationplaner.shared.generated.resources.section_general_data_hint
import congregationplaner.shared.generated.resources.section_midweek_planning
import congregationplaner.shared.generated.resources.section_midweek_planning_hint
import congregationplaner.shared.generated.resources.section_my_service_group
import congregationplaner.shared.generated.resources.section_special_events
import congregationplaner.shared.generated.resources.section_special_events_hint
import congregationplaner.shared.generated.resources.section_user_management
import congregationplaner.shared.generated.resources.section_user_management_hint
import congregationplaner.shared.generated.resources.talk_planning
import congregationplaner.shared.generated.resources.talk_planning_hint
import congregationplaner.uilib.generated.resources.ic_cp_assembly_hall_duo
import congregationplaner.uilib.generated.resources.ic_cp_speaker_audience_duo
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.ui.chip.StatusTone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import congregationplaner.uilib.generated.resources.Res as UiRes

class NavEntriesTest {
    private val all = CongregationSection.entries

    @Test
    fun `phone shows the talk planning as one entry`() {
        val entries = congregationEntries(all, CongregationSection.EXTERNAL_SPEAKERS, isWide = false) {}

        assertEquals(
            listOf(
                Res.string.section_general_data,
                Res.string.section_user_management,
                Res.string.section_special_events,
                Res.string.section_event_types,
                Res.string.section_announcements,
                Res.string.section_my_service_group,
                Res.string.section_midweek_planning,
                Res.string.talk_planning,
            ),
            entries.map { it.label },
        )
        val talk = entries.last()
        assertTrue(talk.selected)
        assertEquals(StatusTone.Mint, talk.tone)
        assertEquals(Res.string.talk_planning_hint, talk.supportingText)
    }

    @Test
    fun `phone entry for the talk planning opens its first part`() {
        var opened: CongregationSection? = null
        congregationEntries(all, null, isWide = false) { opened = it }.last().onClick()

        assertEquals(CongregationSection.WEEKEND_TALKS, opened)
    }

    @Test
    fun `wide window shows a heading with the parts nested below`() {
        val entries = congregationEntries(all, CongregationSection.TALK_HISTORY, isWide = true) {}

        val heading = entries.single { it.heading }
        assertEquals(Res.string.talk_planning, heading.label)
        val parts = entries.dropWhile { !it.heading }.drop(1)
        assertEquals(CongregationSection.talkPlanning.map { it.label }, parts.map { it.label })
        assertTrue(parts.all { it.nested })
        assertEquals(listOf(false, false, false, false, true, false), parts.map { it.selected })
        assertFalse(heading.selected)
    }

    @Test
    fun `only the visible parts of the talk planning appear`() {
        val sections = listOf(CongregationSection.EXTERNAL_SPEAKERS)

        assertEquals(
            listOf(Res.string.talk_planning),
            congregationEntries(sections, null, isWide = false) {
            }.map { it.label },
        )
        assertEquals(
            listOf(Res.string.talk_planning, Res.string.section_external_speakers),
            congregationEntries(sections, null, isWide = true) {}.map { it.label },
        )
    }

    @Test
    fun `without a talk planner there is no talk entry`() {
        val sections = listOf(CongregationSection.GENERAL_DATA, CongregationSection.USER_MANAGEMENT)

        assertEquals(2, congregationEntries(sections, null, isWide = true) {}.size)
    }

    @Test
    fun `supporting texts and tones follow the design`() {
        val entries = congregationEntries(all, null, isWide = false) {}.associateBy { it.label }

        assertEquals(
            Res.string.section_general_data_hint,
            entries.getValue(Res.string.section_general_data).supportingText,
        )
        assertEquals(
            Res.string.section_user_management_hint,
            entries.getValue(Res.string.section_user_management).supportingText,
        )
        assertEquals(
            Res.string.section_special_events_hint,
            entries.getValue(Res.string.section_special_events).supportingText,
        )
        assertEquals(StatusTone.Sky, entries.getValue(Res.string.section_midweek_planning).tone)
        assertEquals(
            Res.string.section_midweek_planning_hint,
            entries.getValue(Res.string.section_midweek_planning).supportingText,
        )
        assertFalse(entries.getValue(Res.string.section_general_data).nested)
        assertFalse(entries.getValue(Res.string.section_user_management).nested)
        assertEquals(StatusTone.Gold, CongregationGroup.ADMINISTRATION.tone)
        assertNull(CongregationGroup.PLANNING.tone)
    }

    @Test
    fun `group headings get their icons`() {
        assertEquals(UiRes.drawable.ic_cp_assembly_hall_duo, CongregationGroup.ADMINISTRATION.icon)
        assertEquals(UiRes.drawable.ic_cp_speaker_audience_duo, CongregationGroup.PLANNING.icon)
    }

    @Test
    fun `global entries mark the selection`() {
        val entries = globalEntries(GlobalSection.entries, GlobalSection.TALK_REFERENCE) {}

        assertEquals(listOf(false, true, false), entries.map { it.selected })
    }

    @Test
    fun `open approvals show as a badge on the user management`() {
        val entries = congregationEntries(all, null, isWide = false, pendingApprovals = 3) {}.associateBy { it.label }

        assertEquals(
            UiText(Res.string.badge_open, listOf(3)),
            entries.getValue(Res.string.section_user_management).badge,
        )
        assertNull(entries.getValue(Res.string.section_general_data).badge)
    }

    @Test
    fun `without open approvals there is no badge`() {
        val entries = congregationEntries(all, null, isWide = false, pendingApprovals = 0) {}

        assertTrue(entries.all { it.badge == null })
    }
}
