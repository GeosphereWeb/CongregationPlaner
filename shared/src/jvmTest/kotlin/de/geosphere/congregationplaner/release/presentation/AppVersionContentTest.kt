package de.geosphere.congregationplaner.release.presentation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.release_lock_message
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.ui.overlay.OverlayHost
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AppVersionContentTest {
    private val saved =
        AppVersionUiState("0.7.0", ReleaseRequirement("0.6.0", LINK), minVersion = "0.6.0", downloadUrl = LINK)
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: AppVersionUiState) = setContent {
        val actions = AppVersionActions(
            onTestLink = { calls += "test" },
            onSave = { calls += "save" },
            onConfirmSave = { calls += "confirm" },
            onDismissConfirm = { calls += "dismiss" },
        )
        PreviewThemeWrapper { OverlayHost { AppVersionContent(state, actions) } }
    }

    @Test
    fun `an unchanged form cannot be saved but its link can be tested`() = runComposeUiTest {
        show(saved)

        onNodeWithText("Diese App: 0.7.0").assertExists()
        onNodeWithText("Speichern").assertIsNotEnabled()
        onNodeWithText("Link testen").performClick()

        assertEquals(listOf("test"), calls)
    }

    @Test
    fun `a changed form can be saved`() = runComposeUiTest {
        show(saved.copy(minVersion = "0.7.0"))

        onNodeWithText("Speichern").assertIsEnabled().performClick()

        assertEquals(listOf("save"), calls)
    }

    @Test
    fun `blocking older apps needs a confirmation`() = runComposeUiTest {
        val message = UiText(Res.string.release_lock_message, listOf("0.7.0"))
        show(saved.copy(minVersion = "0.7.0", confirmMessage = message))

        onNodeWithText("Alle Apps vor 0.7.0 werden sofort gesperrt.").assertExists()
        onNodeWithText("Sperren").performClick()

        assertEquals(listOf("confirm"), calls)
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
