package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.user.domain.model.Absence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SlotDetailContentTest {
    @Test
    fun `the editor of a planner marks an absent speaker`() = runComposeUiTest {
        val day = LocalDate(2027, 1, 17)
        val slot = TalkSlot(
            day,
            LocalTime(10, 0),
            speakerMemberId = "m",
            speakerLastName = "Muster",
            speakerFirstName = "Max",
        )
        val state = TalkScheduleUiState(year = 2027, canPlan = true, absences = listOf(Absence("a", "m", day, day)))
        setContent {
            PreviewThemeWrapper {
                Column {
                    SlotDetailContent(state, TalkSlotEditorState(slot, slot), null, TalkScheduleActions())
                }
            }
        }

        onNodeWithText("Muster, Max abwesend").assertExists()
    }
}
