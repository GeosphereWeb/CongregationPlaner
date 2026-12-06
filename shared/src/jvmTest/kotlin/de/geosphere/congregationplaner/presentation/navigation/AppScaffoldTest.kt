package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.home.presentation.HomeUiState
import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppScaffoldTest {
    @Test
    fun homeShowsRolesThatArriveAfterTheFirstFrame() = runComposeUiTest {
        // Beim Start kommen die Rollen erst nach dem ersten Bild; Home darf nicht beim leeren Stand stehen bleiben (CP-229).
        var navigation by mutableStateOf(AppNavigationUiState())
        setContent {
            AppScaffold(
                state = navigation,
                firebaseStatus = "",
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

    private companion object {
        const val NO_ROLE = "sobald dir eine Rolle zugewiesen ist"
    }
}
