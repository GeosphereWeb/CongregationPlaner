package de.geosphere.congregationplaner.user.presentation.absence

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AbsenceFormTest {
    @Test
    fun `a day is picked in the calendar and past days are not clickable`() = runDesktopComposeUiTest(500, 900) {
        val picked = mutableListOf<LocalDate>()
        val today = LocalDate(2027, 1, 10)
        val state = AbsenceUiState(today = today, memberId = "m", month = YearMonth(2027, 1), isAdding = true)
        setContent {
            PreviewThemeWrapper { AbsenceForm(state, AbsenceActions(onPickDay = { picked += it })) }
        }

        onNodeWithContentDescription("17. Januar 2027").performClick()
        onNodeWithContentDescription("9. Januar 2027").performClick()

        onNodeWithText("Eintragen").assertExists()
        assertEquals(listOf(LocalDate(2027, 1, 17)), picked)
    }
}
