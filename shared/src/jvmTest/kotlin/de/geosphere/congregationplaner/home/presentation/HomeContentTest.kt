package de.geosphere.congregationplaner.home.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.presentation.navigation.AppNavigationActions
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import de.geosphere.congregationplaner.presentation.navigation.VisibleNavigation
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class HomeContentTest {
    @Test
    fun `an assistant without role opens the own service group from the start page`() = runComposeUiTest {
        val opened = mutableListOf<CongregationSection?>()
        setContent {
            PreviewThemeWrapper {
                HomeContent(
                    firebaseStatus = "",
                    congregation = null,
                    state = HomeUiState(),
                    visible = VisibleNavigation(listOf(CongregationSection.MY_SERVICE_GROUP)),
                    actions = AppNavigationActions(onOpenCongregationSection = { opened += it }),
                )
            }
        }

        onNodeWithText("Meine Dienstgruppe").performClick()

        assertEquals(listOf<CongregationSection?>(CongregationSection.MY_SERVICE_GROUP), opened)
    }
}
