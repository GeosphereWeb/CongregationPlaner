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
import de.geosphere.congregationplaner.talk.domain.model.recencyLevelOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.yearsUntil

/** Level and text of the "how long ago" chip, e.g. "vor 5 J. · 2×" (CP-191). */
data class RecencyBadge(val level: RecencyLevel, val label: UiText)

private const val DAYS_PER_WEEK = 7

/**
 * The chip for the last day [lastHeld] and the number of days [count] as seen from [today]: under 7 days "diese
 * Woche", under a month in weeks, under a year in months, otherwise in years; a later day is "geplant", without a day
 * "nie".
 */
fun recencyBadgeOf(lastHeld: LocalDate?, count: Int, today: LocalDate): RecencyBadge {
    val level = recencyLevelOf(lastHeld, today)
    if (lastHeld == null) return RecencyBadge(level, UiText(Res.string.recency_never))
    val days = lastHeld.daysUntil(today)
    val months = lastHeld.monthsUntil(today)
    val years = lastHeld.yearsUntil(today)
    val distance = when {
        days < 0 -> UiText(Res.string.recency_planned)
        days < DAYS_PER_WEEK -> UiText(Res.string.recency_this_week)
        months < 1 -> UiText(Res.string.recency_weeks, listOf(days / DAYS_PER_WEEK))
        years < 1 -> UiText(Res.string.recency_months, listOf(months))
        else -> UiText(Res.string.recency_years, listOf(years))
    }
    return RecencyBadge(level, UiText(Res.string.recency_with_count, listOf(distance, count)))
}

/** Text of a tile for screen readers and without colour vision, e.g. "Vortrag 31, vor 5 J. · 2×". */
fun RecencyBadge.tileDescription(number: Int, blocked: Boolean = false): UiText = UiText(
    if (blocked) Res.string.recency_tile_blocked else Res.string.recency_tile,
    listOf(number, label),
)

/** The legend of the scale: per level the range in words, in the order of [RecencyLevel]. */
fun recencyLegend(): List<RecencyBadge> = listOf(
    RecencyBadge(RecencyLevel.RECENT, UiText(Res.string.recency_under_one)),
    RecencyBadge(RecencyLevel.ONE_TO_TWO_YEARS, UiText(Res.string.recency_one_two)),
    RecencyBadge(RecencyLevel.TWO_TO_FOUR_YEARS, UiText(Res.string.recency_two_four)),
    RecencyBadge(RecencyLevel.FOUR_TO_SIX_YEARS, UiText(Res.string.recency_four_six)),
    RecencyBadge(RecencyLevel.OVER_SIX_YEARS, UiText(Res.string.recency_over_six)),
    RecencyBadge(RecencyLevel.NEVER, UiText(Res.string.recency_never)),
)
