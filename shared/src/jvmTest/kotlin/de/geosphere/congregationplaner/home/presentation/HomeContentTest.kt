package de.geosphere.congregationplaner.home.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.HomeSummary
import de.geosphere.congregationplaner.home.domain.model.TalkSummary
import de.geosphere.congregationplaner.presentation.navigation.AppNavigationActions
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import de.geosphere.congregationplaner.presentation.navigation.VisibleNavigation
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.presentation.language.ProvideAppLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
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
                    firebaseStatus = null,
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

    @Test
    fun `the start page is shown in the selected language`() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.DUTCH)
        val date = LocalDate(2027, 6, 11)
        setContent {
            ProvideAppLocale(language.tag) {
                PreviewThemeWrapper {
                    HomeContent(
                        firebaseStatus = null,
                        congregation = null,
                        state = HomeUiState(
                            HomeSummary(
                                talk = TalkSummary(TalkSlot(date, LocalTime(17, 30), talkNumber = 12), emptyList()),
                                pendingApprovals = 3,
                                events = listOf(HomeEvent("Kongress", date)),
                            ),
                        ),
                        visible = VisibleNavigation(CongregationSection.entries),
                        actions = AppNavigationActions(),
                        today = date,
                    )
                }
            }
        }

        listOf(
            "Deze week",
            "vrijdag, 11 juni",
            "vr, 11 juni",
            "Lezing nr. 12",
            "Spreker nog open",
            "3 goedkeuringen open",
        ).forEach { onAllNodesWithText(it).onFirst().assertExists() }

        // Restores the device locale for the tests that follow.
        language = AppLanguage.SYSTEM
        waitForIdle()
    }
}
