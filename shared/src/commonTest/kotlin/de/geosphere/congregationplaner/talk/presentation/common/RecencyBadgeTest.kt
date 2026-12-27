package de.geosphere.congregationplaner.talk.presentation.common

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.recency_four_six
import congregationplaner.shared.generated.resources.recency_months
import congregationplaner.shared.generated.resources.recency_never
import congregationplaner.shared.generated.resources.recency_one_two
import congregationplaner.shared.generated.resources.recency_over_six
import congregationplaner.shared.generated.resources.recency_planned
import congregationplaner.shared.generated.resources.recency_this_week
import congregationplaner.shared.generated.resources.recency_tile
import congregationplaner.shared.generated.resources.recency_tile_blocked
import congregationplaner.shared.generated.resources.recency_two_four
import congregationplaner.shared.generated.resources.recency_under_one
import congregationplaner.shared.generated.resources.recency_weeks
import congregationplaner.shared.generated.resources.recency_with_count
import congregationplaner.shared.generated.resources.recency_years
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.RecencyLevel
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RecencyBadgeTest {
    private val today = LocalDate(2026, 11, 25)

    private fun badge(lastHeld: LocalDate?, count: Int) = recencyBadgeOf(lastHeld, count, today)

    @Test
    fun `a talk never held shows no count`() {
        assertEquals(RecencyBadge(RecencyLevel.NEVER, UiText(Res.string.recency_never)), badge(null, 0))
    }

    @Test
    fun `a talk planned for a later day is marked as planned`() {
        assertEquals(
            RecencyBadge(
                RecencyLevel.RECENT,
                UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_planned), 1)),
            ),
            badge(LocalDate(2026, 12, 6), 1),
        )
    }

    @Test
    fun `a talk held within the last seven days is this week`() {
        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_this_week), 4)),
            badge(today, 4).label,
        )
        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_this_week), 4)),
            badge(LocalDate(2026, 11, 19), 4).label,
        )
    }

    @Test
    fun `within a month the distance is in weeks`() {
        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_weeks, listOf(2)), 3)),
            badge(LocalDate(2026, 11, 11), 3).label,
        )
    }

    @Test
    fun `within a year the distance is in months`() {
        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_months, listOf(8)), 2)),
            badge(LocalDate(2026, 3, 25), 2).label,
        )
    }

    @Test
    fun `after a year the distance is in years`() {
        assertEquals(
            RecencyBadge(
                RecencyLevel.FOUR_TO_SIX_YEARS,
                UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_years, listOf(5)), 2)),
            ),
            badge(LocalDate(2021, 11, 2), 2),
        )
    }

    @Test
    fun `the legend names every level in order`() {
        assertEquals(
            listOf(
                UiText(Res.string.recency_under_one),
                UiText(Res.string.recency_one_two),
                UiText(Res.string.recency_two_four),
                UiText(Res.string.recency_four_six),
                UiText(Res.string.recency_over_six),
                UiText(Res.string.recency_never),
            ),
            recencyLegend().map { it.label },
        )
        assertEquals(RecencyLevel.entries, recencyLegend().map { it.level })
    }

    @Test
    fun `a tile describes its talk and recency in words`() {
        val label = UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_years, listOf(5)), 2))
        assertEquals(
            UiText(Res.string.recency_tile, listOf(31, label)),
            badge(LocalDate(2021, 11, 2), 2).tileDescription(31),
        )
        assertEquals(
            UiText(Res.string.recency_tile_blocked, listOf(31, label)),
            badge(LocalDate(2021, 11, 2), 2).tileDescription(31, blocked = true),
        )
    }
}
