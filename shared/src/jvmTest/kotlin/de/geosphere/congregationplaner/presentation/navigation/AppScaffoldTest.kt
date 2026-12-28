package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.home.presentation.HomeUiState
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.release.presentation.ReleaseVersionSection
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.presentation.language.ProvideAppLocale
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppScaffoldTest {
    @Test
    fun homeShowsRolesThatArriveAfterTheFirstFrame() = runComposeUiTest {
        // At start the roles arrive only after the first frame; Home must not stay on the empty state (CP-229).
        var navigation by mutableStateOf(AppNavigationUiState())
        setContent {
            AppScaffold(
                state = navigation,
                firebaseStatus = null,
                currentUser = AppUser(uid = "u1"),
                congregation = null,
                home = HomeUiState(),
                actions = AppNavigationActions(),
            )
        }
        onNodeWithText(NO_ROLE, substring = true).assertExists()

        navigation = navigation.copy(visible = VisibleNavigation(globalSections = GlobalSection.entries.take(1)))

        onNodeWithText(NO_ROLE, substring = true).assertDoesNotExist()
    }

    @Test
    fun `menus and headers are shown in the selected language`() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.DUTCH)
        var navigation by mutableStateOf(
            AppNavigationUiState(
                visible = VisibleNavigation(CongregationSection.entries, GlobalSection.entries),
                backStack = listOf(AppRoute.Home, AppRoute.Congregation()),
            ),
        )
        setContent {
            ProvideAppLocale(language.tag) {
                AppScaffold(
                    state = navigation,
                    firebaseStatus = null,
                    currentUser = AppUser(uid = "u1"),
                    congregation = SelectedCongregation(
                        ref = CongregationRef("emea", "europe", "central", "de", "609a", "berlin-mitte"),
                        name = "Berlin-Mitte",
                    ),
                    home = HomeUiState(),
                    actions = AppNavigationActions(),
                )
            }
        }
        listOf("Gemeente", "Instellingen", "Gebruikersbeheer", "Lezingenplanning", "Kies een onderdeel.")
            .forEach { onNodeWithText(it).assertExists() }
        onNodeWithText("KRING ", substring = true).assertExists()

        navigation = navigation.copy(backStack = listOf(AppRoute.Home, AppRoute.Global()))
        onNodeWithText("GLOBAAL").assertExists()

        // Restores the device locale for the tests that follow.
        language = AppLanguage.SYSTEM
        waitForIdle()
    }

    // Not the whole settings page: it creates the auth singleton that other tests want to replace.
    @Test
    fun `the version section is shown in the selected language`() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.DUTCH)
        setContent { ProvideAppLocale(language.tag) { ReleaseVersionSection() } }
        listOf("Wat is er nieuw", "Gebruikte bibliotheken").forEach { onNodeWithText(it).assertExists() }

        language = AppLanguage.SYSTEM
        waitForIdle()
    }

    private companion object {
        const val NO_ROLE = "sobald dir eine Rolle zugewiesen ist"
    }
}
