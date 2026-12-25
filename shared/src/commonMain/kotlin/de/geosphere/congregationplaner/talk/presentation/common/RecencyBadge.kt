package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.RecencyLevel
import de.geosphere.congregationplaner.talk.domain.model.recencyLevelOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.yearsUntil

/** Level and text of the "how long ago" chip, e.g. "vor 5 J. · 2×" (CP-191). */
data class RecencyBadge(val level: RecencyLevel, val label: String)

private const val DAYS_PER_WEEK = 7

/**
 * The chip for the last day [lastHeld] and the number of days [count] as seen from [today]: under 7 days "diese
 * Woche", under a month in weeks, under a year in months, otherwise in years; a later day is "geplant", without a day
 * "nie".
 */
fun recencyBadgeOf(lastHeld: LocalDate?, count: Int, today: LocalDate): RecencyBadge {
    val level = recencyLevelOf(lastHeld, today)
    if (lastHeld == null) return RecencyBadge(level, "nie")
    val days = lastHeld.daysUntil(today)
    val months = lastHeld.monthsUntil(today)
    val years = lastHeld.yearsUntil(today)
    val distance = when {
        days < 0 -> "geplant"
        days < DAYS_PER_WEEK -> "diese Woche"
        months < 1 -> "vor ${days / DAYS_PER_WEEK} Wo."
        years < 1 -> "vor $months Mon."
        else -> "vor $years J."
    }
    return RecencyBadge(level, "$distance · $count×")
}

/** Text of a tile for screen readers and without colour vision, e.g. "Vortrag 31, vor 5 J. · 2×". */
fun RecencyBadge.tileDescription(number: Int, blocked: Boolean = false): String =
    "Vortrag $number, $label" + if (blocked) ", gesperrt" else ""

/** The legend of the scale: per level the range in words, in the order of [RecencyLevel]. */
fun recencyLegend(): List<RecencyBadge> = listOf(
    RecencyBadge(RecencyLevel.RECENT, "unter 1 J. / geplant"),
    RecencyBadge(RecencyLevel.ONE_TO_TWO_YEARS, "1–2 J."),
    RecencyBadge(RecencyLevel.TWO_TO_FOUR_YEARS, "2–4 J."),
    RecencyBadge(RecencyLevel.FOUR_TO_SIX_YEARS, "4–6 J."),
    RecencyBadge(RecencyLevel.OVER_SIX_YEARS, "über 6 J."),
    RecencyBadge(RecencyLevel.NEVER, "nie"),
)
