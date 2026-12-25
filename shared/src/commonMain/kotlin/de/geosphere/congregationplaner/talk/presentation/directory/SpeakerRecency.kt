package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import kotlinx.datetime.LocalDate

/** "How long not here" chip of a speaker; `null` while the visits are not loaded (CP-193). */
internal fun ExternalDirectoryUiState.speakerBadge(speakerId: String, today: LocalDate): RecencyBadge? =
    visits?.let { all -> all[speakerId].let { recencyBadgeOf(it?.lastVisit, it?.count ?: 0, today) } }

/**
 * The filtered speakers for inviting: whoever was never here first, then the oldest visit; scheduled visits lie in the
 * future and therefore come last. Ties by name.
 */
internal val ExternalDirectoryUiState.speakersByLastVisit: List<VisitingSpeaker>
    get() = visibleDirectory.speakers.sortedWith(
        compareBy<VisitingSpeaker, LocalDate?>(nullsFirst()) { visits?.get(it.id)?.lastVisit }
            .thenBy { it.displayName() },
    )

/** The name of a speaker's congregation, empty if it is missing. */
internal fun ExternalDirectoryUiState.congregationName(speaker: VisitingSpeaker): String =
    directory.congregations.firstOrNull { it.id == speaker.congregationId }?.name.orEmpty()

private const val EXCLUDED_SPEAKER_ALPHA = 0.5f

/** A speaker excluded from planning is pale in the list. */
internal fun speakerRowAlpha(speaker: VisitingSpeaker): Float =
    if (speaker.excludedFromPlanning) EXCLUDED_SPEAKER_ALPHA else 1f
