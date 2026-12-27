package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_cutoff_speakers_since
import congregationplaner.shared.generated.resources.planning_cutoff_talks_none
import de.geosphere.congregationplaner.presentation.text.UiText
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PlanningCutoffTextsTest {
    @Test
    fun `a cut-off date is shown with its weekday and a missing one says so`() {
        val day = LocalDate(2025, 11, 2)
        assertEquals(UiText(Res.string.planning_cutoff_speakers_since, listOf(day)), speakerCutoffLabel(day))
        assertEquals(UiText(Res.string.planning_cutoff_talks_none), talkCutoffLabel(null))
    }
}
