package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.yearsUntil

/** How long ago a talk was last given, in the steps of the colour scale (CP-191). */
enum class RecencyLevel {
    /** Less than a year ago or already scheduled for a later day. */
    RECENT,
    ONE_TO_TWO_YEARS,
    TWO_TO_FOUR_YEARS,
    FOUR_TO_SIX_YEARS,
    OVER_SIX_YEARS,

    /** Never given. */
    NEVER,
}

private const val TWO_YEARS = 2
private const val FOUR_YEARS = 4
private const val SIX_YEARS = 6

/**
 * The level for the last day [lastHeld] as seen from [today]; full years are counted, exactly on a boundary the older
 * level applies (exactly 2 years → [RecencyLevel.TWO_TO_FOUR_YEARS]). A day after [today] is scheduled and counts as
 * [RecencyLevel.RECENT].
 */
fun recencyLevelOf(lastHeld: LocalDate?, today: LocalDate): RecencyLevel {
    if (lastHeld == null) return RecencyLevel.NEVER
    if (lastHeld > today) return RecencyLevel.RECENT
    val years = lastHeld.yearsUntil(today)
    return when {
        years < 1 -> RecencyLevel.RECENT
        years < TWO_YEARS -> RecencyLevel.ONE_TO_TWO_YEARS
        years < FOUR_YEARS -> RecencyLevel.TWO_TO_FOUR_YEARS
        years < SIX_YEARS -> RecencyLevel.FOUR_TO_SIX_YEARS
        else -> RecencyLevel.OVER_SIX_YEARS
    }
}
