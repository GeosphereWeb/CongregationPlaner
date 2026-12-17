package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DemoModeBannerTest {
    @Test
    fun `the banner tells a demo member that nothing is saved`() = runComposeUiTest {
        setContent { DemoModeBanner() }

        onNodeWithText("Demomodus – Änderungen werden nicht gespeichert").assertIsDisplayed()
    }
}
