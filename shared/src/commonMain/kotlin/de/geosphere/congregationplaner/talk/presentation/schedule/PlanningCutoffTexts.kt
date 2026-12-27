package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_cutoff_speakers_none
import congregationplaner.shared.generated.resources.planning_cutoff_speakers_since
import congregationplaner.shared.generated.resources.planning_cutoff_talks_none
import congregationplaner.shared.generated.resources.planning_cutoff_talks_since
import de.geosphere.congregationplaner.presentation.text.UiText
import kotlinx.datetime.LocalDate

/** Label of the speaker cut-off date, e.g. "Redner frei seit So, 01.11.2026" or "Redner: kein Stichtag". */
internal fun speakerCutoffLabel(date: LocalDate?): UiText = date
    ?.let { UiText(Res.string.planning_cutoff_speakers_since, listOf(it)) }
    ?: UiText(Res.string.planning_cutoff_speakers_none)

/** As [speakerCutoffLabel] for the talks. */
internal fun talkCutoffLabel(date: LocalDate?): UiText = date
    ?.let { UiText(Res.string.planning_cutoff_talks_since, listOf(it)) }
    ?: UiText(Res.string.planning_cutoff_talks_none)
