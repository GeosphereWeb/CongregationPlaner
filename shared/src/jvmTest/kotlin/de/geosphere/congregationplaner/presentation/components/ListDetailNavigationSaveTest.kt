package de.geosphere.congregationplaner.presentation.components

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, ExperimentalMaterial3AdaptiveApi::class)
class ListDetailNavigationSaveTest {
    private data class State(override val isSaving: Boolean) : ListDetailState {
        override val hasDetail = true
        override val errorMessage: Any? = null
    }

    @Test
    fun `after a save on a small screen the screen decides how to leave`() = runDesktopComposeUiTest(400, 800) {
        var state by mutableStateOf(State(isSaving = false))
        var saved = 0
        var closed = 0
        setContent {
            PreviewThemeWrapper {
                rememberListDetailNavigation(state, onClose = { closed++ }, onSaved = { saved++ })
            }
        }

        state = State(isSaving = true)
        waitForIdle()
        state = State(isSaving = false)
        waitForIdle()

        assertEquals(1, saved)
        assertEquals(0, closed)
    }
}
