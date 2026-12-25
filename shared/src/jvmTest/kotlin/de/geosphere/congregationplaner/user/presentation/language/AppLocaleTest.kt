@file:OptIn(ExperimentalTestApi::class)

package de.geosphere.congregationplaner.user.presentation.language

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.appearance_title
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.presentation.theme.ThemeSection
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class AppLocaleTest {
    @Test
    fun `switching the language changes the texts and keeps remembered state`() = runComposeUiTest {
        val device = Locale.getDefault()
        var language by mutableStateOf(AppLanguage.DUTCH)
        var created = 0
        setContent {
            ProvideAppLocale(language.tag) {
                remember { created++ }
                Text(stringResource(Res.string.appearance_title))
            }
        }
        onNodeWithText("Weergave").assertExists()

        language = AppLanguage.ENGLISH
        onNodeWithText("Appearance").assertExists()

        language = AppLanguage.GERMAN
        onNodeWithText("Darstellung").assertExists()

        language = AppLanguage.SYSTEM
        waitForIdle()
        assertEquals(device, Locale.getDefault())
        assertEquals(1, created)
    }

    @Test
    fun `the appearance and language settings are shown in the selected language`() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.DUTCH)
        setContent {
            ProvideAppLocale(language.tag) {
                Column {
                    ThemeSection()
                    LanguageSection()
                }
            }
        }
        listOf("Weergave", "Nachtblauw", "Blauw", "Paars", "Licht", "Donker", "Taal", "Nederlands")
            .forEach { onNodeWithText(it).assertExists() }

        // Restores the device locale for the tests that follow.
        language = AppLanguage.SYSTEM
        waitForIdle()
    }
}
