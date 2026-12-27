package de.geosphere.congregationplaner.talk.presentation.picker

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.picker_blocked
import congregationplaner.shared.generated.resources.picker_last_planned
import congregationplaner.shared.generated.resources.picker_never_planned
import congregationplaner.shared.generated.resources.picker_not_since
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate

/** An entry in the picker dialog with the day it was last scheduled and whether a cut-off date blocks it. */
internal data class Suggestion<T>(
    val item: T,
    val lastPlanned: LocalDate?,
    val blocked: Boolean,
    /** Older slots are not loaded; without [lastPlanned] only "not since this day" is then known. */
    val knownFrom: LocalDate? = null,
) {
    /** Hint below the name, e.g. "zuletzt eingeplant So, 02.11.2025". */
    val note: UiText
        get() = when {
            lastPlanned == null && knownFrom != null -> UiText(Res.string.picker_not_since, listOf(knownFrom))
            lastPlanned == null -> UiText(Res.string.picker_never_planned)
            blocked -> UiText(Res.string.picker_blocked, listOf(lastPlanned))
            else -> UiText(Res.string.picker_last_planned, listOf(lastPlanned))
        }
}

/**
 * The suggestions: first the free entries not scheduled for the longest (never scheduled at the top), then with
 * [showBlocked] the blocked ones. With the same day the order of the list (name or number) is kept.
 */
internal fun <T> List<T>.suggested(
    lastPlanned: (T) -> LocalDate?,
    blocked: (T) -> Boolean,
    showBlocked: Boolean,
    knownFrom: LocalDate? = null,
): List<Suggestion<T>> = map { Suggestion(it, lastPlanned(it), blocked(it), knownFrom) }
    .filter { showBlocked || !it.blocked }
    .sortedWith(compareBy({ it.blocked }, { it.lastPlanned }))

internal fun List<Talk>.suggested(usage: PlanningUsage, showBlocked: Boolean): List<Suggestion<Talk>> = suggested(
    { usage.talkLastPlanned[it.number] },
    { usage.isTalkBlocked(it.number) },
    showBlocked,
    usage.settings.slotsNeededFrom,
)

internal fun List<MemberRef>.suggestedMembers(usage: PlanningUsage, showBlocked: Boolean): List<Suggestion<MemberRef>> =
    suggested(
        { usage.memberLastPlanned[it.memberId] },
        { usage.isMemberBlocked(it.memberId) },
        showBlocked,
        usage.settings.slotsNeededFrom,
    )

internal fun List<ExternalSpeaker>.suggestedExternal(
    usage: PlanningUsage,
    showBlocked: Boolean,
): List<Suggestion<ExternalSpeaker>> = suggested(
    { usage.externalLastPlanned[it.id] },
    { usage.isExternalBlocked(it.id) },
    showBlocked,
    usage.settings.slotsNeededFrom,
)

/**
 * External speakers who give the talk [talkNumber]; whoever has no talks stored is always selectable.
 * The selection never offers speakers excluded from planning.
 */
internal fun List<ExternalSpeaker>.offering(talkNumber: Int?): List<ExternalSpeaker> =
    filter { !it.excludedFromPlanning && talkNumber.isOfferedIn(it.talkNumbers) }

/** Local speakers who give the talk [talkNumber]; whoever has no talks stored is always selectable. */
internal fun List<MemberRef>.offeringMembers(talkNumber: Int?): List<MemberRef> =
    filter { talkNumber.isOfferedIn(it.talkNumbers) }

private fun Int?.isOfferedIn(talkNumbers: List<Int>): Boolean =
    this == null || talkNumbers.isEmpty() || this in talkNumbers

/** The talks with the numbers [talkNumbers]; without speaker (`null`) or without stored talks all of them. */
internal fun List<Talk>.offeredBy(talkNumbers: List<Int>?): List<Talk> {
    val numbers = talkNumbers?.takeIf { it.isNotEmpty() } ?: return this
    return filter { it.number in numbers }
}

/** The external speaker from the list assigned in the slot; `null` without external speaker or if missing. */
internal fun TalkSlot.selectedExternal(speakers: List<ExternalSpeaker>): ExternalSpeaker? =
    externalSpeakerId?.let { id -> speakers.firstOrNull { it.id == id } }

/** The talks of the speaker assigned in the slot, local or external; `null` without (known) speaker. */
internal fun TalkSlot.selectedSpeakerTalks(members: List<MemberRef>, externals: List<ExternalSpeaker>): List<Int>? =
    speakerMemberId?.let { id -> members.firstOrNull { it.memberId == id }?.talkNumbers }
        ?: selectedExternal(externals)?.talkNumbers
