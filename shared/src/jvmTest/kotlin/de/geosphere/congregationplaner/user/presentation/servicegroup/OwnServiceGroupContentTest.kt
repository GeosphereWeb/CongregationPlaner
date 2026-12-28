package de.geosphere.congregationplaner.user.presentation.servicegroup

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class OwnServiceGroupContentTest {
    private fun ComposeUiTest.show(state: OwnServiceGroupUiState) = setContent {
        PreviewThemeWrapper { OwnServiceGroupContent(state, onDismissError = {}) }
    }

    @Test
    fun `a tapped member shows and hides the contact data`() = runComposeUiTest {
        show(previewOwnServiceGroup)
        onNodeWithText("Gruppe Nord").assertIsDisplayed()
        onNodeWithText("Handy: +49 170 1234567").assertDoesNotExist()

        onNodeWithText("Muster Max").performClick()
        onNodeWithText("Handy: +49 170 1234567").assertIsDisplayed()

        onNodeWithText("Muster Max").performClick()
        onNodeWithText("Handy: +49 170 1234567").assertDoesNotExist()
    }

    @Test
    fun `without the task there is no group`() = runComposeUiTest {
        show(OwnServiceGroupUiState(isLoading = false))

        onNodeWithText("Dafür fehlt dir die Berechtigung.").assertIsDisplayed()
    }

    @Test
    fun `a missing group is explained`() = runComposeUiTest {
        show(OwnServiceGroupUiState(canView = true, isLoading = false))

        onNodeWithText("Deine Dienstgruppe wurde nicht gefunden.").assertIsDisplayed()
    }

    @Test
    fun `a failure is shown instead of the group`() = runComposeUiTest {
        show(OwnServiceGroupUiState(canView = true, isLoading = false, errorMessage = rawText("offline")))

        onNodeWithText("offline").assertIsDisplayed()
        onNodeWithText("Deine Dienstgruppe wurde nicht gefunden.").assertDoesNotExist()
    }
}
