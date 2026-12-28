package de.geosphere.congregationplaner.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.announce_title
import congregationplaner.shared.generated.resources.audience_brothers
import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.notification.presentation.AnnouncementContent
import de.geosphere.congregationplaner.notification.presentation.AnnouncementDraft
import de.geosphere.congregationplaner.notification.presentation.AnnouncementUiState
import de.geosphere.congregationplaner.ui.overlay.OverlayHost
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/** A field without focus has no on-screen keyboard, so focus stands for the keyboard here. */
@OptIn(ExperimentalTestApi::class)
class KeyboardDismissTest {
    @Test
    fun `a tap on an empty spot clears the focus`() = withFocusedField {
        onNodeWithTag(EMPTY).performTouchInput { click() }

        onNodeWithTag(FIELD).assertIsNotFocused()
    }

    @Test
    fun `a tap into the focused field keeps the focus`() = withFocusedField {
        onNodeWithTag(FIELD).performTouchInput { click() }

        onNodeWithTag(FIELD).assertIsFocused()
    }

    @Test
    fun `scrolling by touch clears the focus`() = withFocusedField {
        onNodeWithTag(PAGE).performTouchInput { swipeUp() }

        onNodeWithTag(FIELD).assertIsNotFocused()
    }

    @Test
    fun `swiping sideways through a long text keeps the focus`() = withFocusedField {
        onNodeWithTag(FIELD).performTouchInput { swipeLeft() }

        onNodeWithTag(FIELD).assertIsFocused()
    }

    @Test
    fun `the mouse wheel keeps the focus`() = withFocusedField {
        onNodeWithTag(PAGE).performMouseInput { scroll(5f) }

        onNodeWithTag(FIELD).assertIsFocused()
    }

    @Test
    fun `done on the keyboard clears the focus`() = withFocusedField {
        onNodeWithTag(FIELD).performImeAction()

        onNodeWithTag(FIELD).assertIsNotFocused()
    }

    @Test
    fun `a tap on an empty spot of a side page clears the focus`() =
        withFocusedField({ SidePage(title = "Form", onDismiss = {}) { Page() } }) {
            onNodeWithTag(EMPTY).performTouchInput { click() }

            onNodeWithTag(FIELD).assertIsNotFocused()
        }

    @Test
    fun `choosing a recipient by touch selects the chip and clears the focus`() = chooseRecipient(InputMode.Touch) {
        onNode(isFocused()).assertDoesNotExist()
    }

    @Test
    fun `choosing a recipient with the keyboard keeps the focus on the chip`() = chooseRecipient(InputMode.Keyboard) {
        onNodeWithText(brothers).assertIsFocused()
    }

    // The UI follows the default locale, which other tests may change.
    private val brothers = runBlocking { getString(Res.string.audience_brothers) }

    private val titleLabel = runBlocking { getString(Res.string.announce_title) }

    /** Desktop chips take the focus when pressed, phone chips do not; either way touch must leave nothing focused. */
    private fun chooseRecipient(mode: InputMode, check: ComposeUiTest.() -> Unit) = runComposeUiTest {
        var draft = AnnouncementDraft()
        setContent {
            CompositionLocalProvider(LocalInputModeManager provides FixedInputMode(mode)) {
                OverlayHost { AnnouncementContent(AnnouncementUiState(canSend = true), { draft = it }) }
            }
        }
        // String resources load asynchronously.
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(brothers).fetchSemanticsNodes().isNotEmpty() }
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(titleLabel).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(titleLabel).performClick().assertIsFocused()

        onNodeWithText(brothers).performClick()

        assertEquals(setOf(EventAudience.BROTHERS), draft.groups)
        check()
    }

    private fun withFocusedField(content: @Composable () -> Unit = { Page() }, check: ComposeUiTest.() -> Unit) =
        runComposeUiTest {
            setContent { OverlayHost { content() } }
            onNodeWithTag(FIELD).performClick().assertIsFocused()
            check()
        }

    @Composable
    private fun Page() = Column(Modifier.fillMaxSize().testTag(PAGE).verticalScroll(rememberScrollState())) {
        BasicTextField(
            value = "a long text ".repeat(50),
            onValueChange = {},
            singleLine = true,
            // On Android a single-line field without an action reports Done as well.
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().testTag(FIELD),
        )
        Spacer(Modifier.fillMaxWidth().height(200.dp).testTag(EMPTY))
        Spacer(Modifier.height(3000.dp))
    }

    private class FixedInputMode(override val inputMode: InputMode) : InputModeManager {
        override fun requestInputMode(inputMode: InputMode) = inputMode == this.inputMode
    }

    private companion object {
        const val FIELD = "field"
        const val EMPTY = "empty"
        const val PAGE = "page"
    }
}
