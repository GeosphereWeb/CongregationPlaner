package de.geosphere.congregationplaner.release.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RequiredUpdateScreenTest {
    private val blocked = RequiredUpdate("0.6.0", "0.7.0", LINK)
    private var update by mutableStateOf<RequiredUpdate?>(blocked)

    private fun ComposeUiTest.show(openUri: (String) -> Unit = {}) = setContent {
        val handler = object : UriHandler {
            override fun openUri(uri: String) = openUri(uri)
        }
        CompositionLocalProvider(LocalUriHandler provides handler) {
            PreviewThemeWrapper { RequiredUpdateGate(update) { Text("Inhalt der App") } }
        }
    }

    @Test
    fun `an outdated app shows nothing but the update`() = runComposeUiTest {
        show()

        onNodeWithText("Inhalt der App").assertDoesNotExist()
        onNodeWithText("Diese Version (0.6.0) wird nicht mehr unterstützt.", substring = true).assertIsDisplayed()
        onNodeWithText("Bitte installiere mindestens Version 0.7.0.", substring = true).assertIsDisplayed()
        onNodeWithText("Neue Version laden").assertIsDisplayed()
    }

    @Test
    fun `the block starts and ends while the app is open`() = runComposeUiTest {
        update = null
        show()
        onNodeWithText("Inhalt der App").assertIsDisplayed()

        update = blocked
        waitForIdle()
        onNodeWithText("Inhalt der App").assertDoesNotExist()

        update = null
        waitForIdle()
        onNodeWithText("Inhalt der App").assertIsDisplayed()
    }

    @Test
    fun `the button opens the download link`() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show { opened += it }

        onNodeWithText("Neue Version laden").performClick()

        assertEquals(listOf(LINK), opened)
        onNodeWithText(LINK).assertDoesNotExist()
    }

    @Test
    fun `a link that cannot be opened is shown as text`() = runComposeUiTest {
        show { throw IllegalArgumentException("no browser") }

        onNodeWithText("Neue Version laden").performClick()

        onNodeWithText(LINK).assertIsDisplayed()
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
