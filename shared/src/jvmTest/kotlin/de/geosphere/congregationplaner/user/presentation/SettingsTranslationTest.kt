package de.geosphere.congregationplaner.user.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod
import de.geosphere.congregationplaner.auth.domain.model.SignInOptions
import de.geosphere.congregationplaner.auth.presentation.SignInMethodsActions
import de.geosphere.congregationplaner.auth.presentation.SignInMethodsContent
import de.geosphere.congregationplaner.auth.presentation.SignInMethodsUiState
import de.geosphere.congregationplaner.auth.presentation.WeakPasswordNotice
import de.geosphere.congregationplaner.auth.presentation.passwordHints
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.presentation.contact.ContactFields
import de.geosphere.congregationplaner.user.presentation.language.ProvideAppLocale
import de.geosphere.congregationplaner.user.presentation.profile.MessageTemplatesActions
import de.geosphere.congregationplaner.user.presentation.profile.MessageTemplatesForm
import de.geosphere.congregationplaner.user.presentation.profile.MessageTemplatesUiState
import de.geosphere.congregationplaner.user.presentation.profile.OwnProfileActions
import de.geosphere.congregationplaner.user.presentation.profile.OwnProfileForm
import de.geosphere.congregationplaner.user.presentation.profile.OwnProfilePart
import de.geosphere.congregationplaner.user.presentation.profile.OwnProfileUiState
import de.geosphere.congregationplaner.user.presentation.profile.TemplateDraft
import de.geosphere.congregationplaner.user.presentation.profile.TemplatePage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SettingsTranslationTest {
    private var shown by mutableStateOf(AppLanguage.SYSTEM)

    @Test
    fun `profile and contact fields are shown in Dutch`() = translated {
        show {
            OwnProfileForm(OwnProfileUiState(), OwnProfileActions(), OwnProfilePart.CONTACT, showAddress = true)
            ContactFields(
                MemberProfile(emergencyContacts = listOf(EmergencyContact(phones = listOf("030 123456")))),
                enabled = true,
                onChange = {},
            )
        }

        listOf("Voornaam", "Opslaan", "Straat en huisnummer", "Noodcontacten", "Contact 1", "Telefoon 1").forEach {
            onAllNodesWithText(it)[0].assertExists()
        }
    }

    @Test
    fun `templates and their page are shown in Dutch`() = translated {
        val template = DEFAULT_MESSAGE_TEMPLATES[1]
        show {
            MessageTemplatesForm(
                MessageTemplatesUiState(DEFAULT_MESSAGE_TEMPLATES, canAddTemplate = true),
                MessageTemplatesActions(),
            )
            TemplatePage(
                TemplateDraft(1, template, template, isValid = true),
                MessageTemplatesUiState(DEFAULT_MESSAGE_TEMPLATES, canRemoveTemplate = true),
                MessageTemplatesActions(),
            )
        }

        onNodeWithText("Sjabloon bewerken").assertExists()
        onNodeWithText("Agendapunt bijvoegen").assertExists()
        onNodeWithText("Voornaam van de spreker").assertExists()
        onNodeWithText("Tijdelijke aanduidingen tonen").assertExists()
        // The close button comes from the UI library.
        onNodeWithContentDescription("Sluiten").assertExists()

        onNodeWithText("Verwijderen").performClick()
        onNodeWithText("Annuleren").assertExists()
    }

    @Test
    fun `sign-in methods and password rules are shown in Dutch`() = translated {
        show {
            SignInMethodsContent(
                SignInMethodsUiState(SignInOptions(setOf(SignInMethod.GOOGLE), true), password = "abc"),
                SignInMethodsActions(),
            )
        }

        listOf("E-mail en wachtwoord", "niet gekoppeld", "Minstens 10 tekens – nog 7", "Een hoofdletter").forEach {
            onNodeWithText(it).assertExists()
        }
    }

    @Test
    fun `the weak password notice names the missing rules and where to change it in German`() = translated {
        show(AppLanguage.GERMAN) {
            WeakPasswordNotice(passwordHints("sonntag-2026").filterNot { it.met }, onDismiss = {})
        }

        onNodeWithText("Es fehlt: Ein Großbuchstabe. Ändere es unter Einstellungen › Anmeldung.").assertExists()
    }

    /** Restores the device locale afterwards for the tests that follow. */
    private fun translated(test: ComposeUiTest.() -> Unit) = runComposeUiTest {
        try {
            test()
        } finally {
            shown = AppLanguage.SYSTEM
            waitForIdle()
        }
    }

    private fun ComposeUiTest.show(language: AppLanguage = AppLanguage.DUTCH, content: @Composable () -> Unit) {
        shown = language
        setContent {
            ProvideAppLocale(shown.tag) {
                PreviewThemeWrapper { Column(Modifier.verticalScroll(rememberScrollState())) { content() } }
            }
        }
    }
}
