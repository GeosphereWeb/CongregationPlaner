package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class FreeEntryEditingTest {
    private val slot = TalkSlot(
        LocalDate(2027, 1, 17),
        LocalTime(10, 0),
        talkTitle = "Ein weises Herz",
        speakerLastName = "Huber",
        speakerFirstName = "",
    )

    // The first "change" belongs to the talk card, the second one to the speaker card.
    private fun assertPickerStartsWith(changeButton: Int, text: String) = runDesktopComposeUiTest(500, 2000) {
        setContent {
            PreviewThemeWrapper {
                Column {
                    SlotDetailContent(
                        TalkScheduleUiState(year = 2027, canPlan = true),
                        TalkSlotEditorState(slot, slot),
                        null,
                        TalkScheduleActions(),
                    )
                }
            }
        }

        onAllNodesWithText("Ändern")[changeButton].performClick()

        onNode(hasSetTextAction() and hasText(text)).assertExists()
    }

    @Test
    fun `changing a talk entered by hand starts with its title`() = assertPickerStartsWith(0, "Ein weises Herz")

    @Test
    fun `changing a speaker entered by hand starts with the name`() = assertPickerStartsWith(1, "Huber")
}
