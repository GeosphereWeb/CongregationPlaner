package de.geosphere.congregationplaner.talk.presentation.picker

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.picker_blocked
import congregationplaner.shared.generated.resources.picker_last_planned
import congregationplaner.shared.generated.resources.picker_never_planned
import congregationplaner.shared.generated.resources.picker_not_since
import congregationplaner.shared.generated.resources.recency_months
import congregationplaner.shared.generated.resources.recency_never
import congregationplaner.shared.generated.resources.recency_with_count
import congregationplaner.shared.generated.resources.recency_years
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlanningSuggestionsTest {
    private val cutoff = LocalDate(2025, 6, 1)
    private val talks = listOf(Talk(1, "Eins"), Talk(2, "Zwei"), Talk(3, "Drei"), Talk(4, "Vier"))
    private val usage = PlanningUsage(
        settings = TalkPlanningSettings(speakerFreeSince = cutoff, talkFreeSince = cutoff),
        talkLastPlanned = mapOf(1 to LocalDate(2025, 1, 5), 2 to LocalDate(2026, 3, 1), 4 to LocalDate(2023, 2, 5)),
        memberLastPlanned = mapOf("m1" to LocalDate(2025, 7, 6)),
        externalLastPlanned = mapOf("e2" to LocalDate(2024, 4, 7)),
    )

    @Test
    fun `free talks come first and the longest unplanned ones lead`() {
        val suggestions = talks.suggested(usage, showBlocked = false)

        assertEquals(listOf(3, 4, 1), suggestions.map { it.item.number })
        assertEquals(UiText(Res.string.picker_not_since, listOf(LocalDate(2025, 6, 1))), suggestions[0].note)
        assertEquals(UiText(Res.string.picker_last_planned, listOf(LocalDate(2023, 2, 5))), suggestions[1].note)
    }

    @Test
    fun `blocked talks are shown last with the reason when asked for`() {
        val suggestions = talks.suggested(usage, showBlocked = true)

        assertEquals(listOf(3, 4, 1, 2), suggestions.map { it.item.number })
        assertEquals(true, suggestions.last().blocked)
        assertEquals(UiText(Res.string.picker_blocked, listOf(LocalDate(2026, 3, 1))), suggestions.last().note)
    }

    @Test
    fun `members and external speakers follow the same order`() {
        val members = listOf(MemberRef("m1", "Muster", "Max"), MemberRef("m2", "Beispiel", "Ben"))
        val externals =
            listOf(ExternalSpeaker("e1", "Extern", "Eva", "Nord"), ExternalSpeaker("e2", "Alt", "Al", "Süd"))

        assertEquals(listOf("m2"), members.suggestedMembers(usage, showBlocked = false).map { it.item.memberId })
        assertEquals(listOf("m2", "m1"), members.suggestedMembers(usage, showBlocked = true).map { it.item.memberId })
        assertEquals(listOf("e1", "e2"), externals.suggestedExternal(usage, showBlocked = false).map { it.item.id })
    }

    @Test
    fun `speakers excluded from planning are never offered`() {
        val excluded = ExternalSpeaker(
            "e1",
            "Extern",
            "Eva",
            "Nord",
            talkNumbers = listOf(3),
            excludedFromPlanning = true,
        )
        val free = ExternalSpeaker("e2", "Alt", "Al", "Süd")

        assertEquals(listOf(free), listOf(excluded, free).offering(null))
        assertEquals(listOf(free), listOf(excluded, free).offering(3))
    }

    @Test
    fun `external speakers are limited to the chosen talk and talks to the chosen speaker`() {
        val known = ExternalSpeaker("e1", "Extern", "Eva", "Nord", talkNumbers = listOf(2, 3))
        val unknown = ExternalSpeaker("e2", "Alt", "Al", "Süd")

        assertEquals(listOf(known, unknown), listOf(known, unknown).offering(null))
        assertEquals(listOf(known, unknown), listOf(known, unknown).offering(3))
        assertEquals(listOf(unknown), listOf(known, unknown).offering(4))
        assertEquals(listOf(2, 3), talks.offeredBy(known.talkNumbers).map { it.number })
        assertEquals(talks, talks.offeredBy(unknown.talkNumbers))
        assertEquals(talks, talks.offeredBy(null))
    }

    @Test
    fun `home speakers are limited to the chosen talk`() {
        val known = MemberRef("m1", "Muster", "Max", talkNumbers = listOf(2, 3))
        val unknown = MemberRef("m2", "Beispiel", "Ben")

        assertEquals(listOf(known, unknown), listOf(known, unknown).offeringMembers(null))
        assertEquals(listOf(known, unknown), listOf(known, unknown).offeringMembers(2))
        assertEquals(listOf(unknown), listOf(known, unknown).offeringMembers(4))
    }

    @Test
    fun `the talks of the selected home or external speaker limit the talk list`() {
        val member = MemberRef("m1", "Muster", "Max", talkNumbers = listOf(1))
        val external = ExternalSpeaker("e1", "Extern", "Eva", "Nord", talkNumbers = listOf(2, 3))
        val slot = TalkSlot(LocalDate(2026, 1, 4), LocalTime(10, 0))

        assertEquals(
            listOf(1),
            slot.copy(speakerMemberId = "m1").selectedSpeakerTalks(listOf(member), listOf(external)),
        )
        assertEquals(
            listOf(2, 3),
            slot.copy(externalSpeakerId = "e1").selectedSpeakerTalks(listOf(member), listOf(external)),
        )
        assertNull(slot.copy(speakerMemberId = "gone").selectedSpeakerTalks(listOf(member), listOf(external)))
        assertNull(slot.selectedSpeakerTalks(listOf(member), listOf(external)))
    }

    @Test
    fun `the selected external speaker is found by the id of the slot`() {
        val known = ExternalSpeaker("e1", "Extern", "Eva", "Nord")
        val slot = TalkSlot(LocalDate(2026, 1, 4), LocalTime(10, 0))

        assertEquals(known, slot.copy(externalSpeakerId = "e1").selectedExternal(listOf(known)))
        assertNull(slot.copy(externalSpeakerId = "gone").selectedExternal(listOf(known)))
        assertNull(slot.selectedExternal(listOf(known)))
    }

    @Test
    fun `without a loading limit an entry was never planned`() {
        val unlimited = usage.copy(settings = TalkPlanningSettings(talkFreeSince = cutoff))

        assertEquals(
            UiText(Res.string.picker_never_planned),
            talks.suggested(unlimited, showBlocked = false).first().note,
        )
    }

    @Test
    fun `entries without a known day get no badge when older slots are not loaded`() {
        val today = LocalDate(2026, 11, 25)

        assertNull(usage.talkBadge(3, today))
        assertNull(usage.externalBadge("e1", today))
        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_months, listOf(8)), 0)),
            usage.talkBadge(2, today)?.label,
        )
    }

    @Test
    fun `a talk badge uses last planned day and held count`() {
        val usage = PlanningUsage(talkLastPlanned = mapOf(1 to LocalDate(2021, 11, 2)), talkHeldCount = mapOf(1 to 2))
        val today = LocalDate(2026, 11, 25)

        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_years, listOf(5)), 2)),
            usage.talkBadge(1, today)?.label,
        )
        assertEquals(UiText(Res.string.recency_never), usage.talkBadge(99, today)?.label)
    }

    @Test
    fun `an external badge uses last planned day and visit count`() {
        val usage = PlanningUsage(
            externalLastPlanned = mapOf("e1" to LocalDate(2024, 3, 3)),
            externalVisitCount = mapOf("e1" to 3),
        )
        val today = LocalDate(2026, 11, 25)

        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_years, listOf(2)), 3)),
            usage.externalBadge("e1", today)?.label,
        )
        assertEquals(UiText(Res.string.recency_never), usage.externalBadge("e9", today)?.label)
    }
}
