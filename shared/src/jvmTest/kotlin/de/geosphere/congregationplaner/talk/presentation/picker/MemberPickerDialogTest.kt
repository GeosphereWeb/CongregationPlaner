package de.geosphere.congregationplaner.talk.presentation.picker

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MemberPickerDialogTest {
    @Test
    fun `an absent member is marked and cannot be chosen`() = runComposeUiTest {
        val chosen = mutableListOf<String>()
        setContent {
            PreviewThemeWrapper {
                MemberPickerDialog(
                    title = "Vorsitz",
                    members = listOf(MemberRef("1", "Muster", "Max"), MemberRef("2", "Berg", "Tim")),
                    absentIds = setOf("1"),
                    onSelect = { chosen += it.memberId },
                    onDismiss = {},
                )
            }
        }

        onNodeWithText("Muster, Max", substring = true).assertIsNotEnabled().performClick()
        onNodeWithText("Berg, Tim", substring = true).performClick()

        assertEquals(listOf("2"), chosen)
    }
}
