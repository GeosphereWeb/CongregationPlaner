package de.geosphere.congregationplaner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.app_icon
import congregationplaner.shared.generated.resources.dummy
import congregationplaner.shared.generated.resources.login_sign_in
import congregationplaner.shared.generated.resources.login_step
import congregationplaner.shared.generated.resources.menu_copy
import congregationplaner.shared.generated.resources.menu_edit
import congregationplaner.shared.generated.resources.menu_file
import congregationplaner.shared.generated.resources.menu_new
import congregationplaner.shared.generated.resources.menu_open
import congregationplaner.shared.generated.resources.menu_quit
import congregationplaner.shared.generated.resources.menu_reload
import congregationplaner.shared.generated.resources.save
import congregationplaner.shared.generated.resources.select_paste
import de.geosphere.congregationplaner.auth.data.FirebaseSupport
import de.geosphere.congregationplaner.auth.presentation.LoginActions
import de.geosphere.congregationplaner.auth.presentation.LoginContent
import de.geosphere.congregationplaner.auth.presentation.LoginForm
import de.geosphere.congregationplaner.auth.presentation.LoginStep
import de.geosphere.congregationplaner.auth.presentation.LoginUiState
import de.geosphere.congregationplaner.firestore.DesktopFirestoreCache
import de.geosphere.congregationplaner.organization.presentation.selection.InviteLinkInbox
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.presentation.DesktopUriHandler
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.user.data.createLanguagePreferenceRepository
import de.geosphere.congregationplaner.user.presentation.language.ProvideAppLocale
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun main(args: Array<String>) {
    FirebaseSupport.initialize()
    // An invitation link can be passed as a start argument.
    InviteLinkInbox.deliver(args.firstOrNull())

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Congregation Planer",
            icon = painterResource(Res.drawable.app_icon),
        ) {
            val language by createLanguagePreferenceRepository().language.collectAsState()
            ProvideAppLocale(language.tag) {
                MenuBar {
                    Menu(stringResource(Res.string.menu_file)) {
                        // The desktop app reads Firestore only once and after its own saves (CP-214); changes by
                        // others appear after "reload".
                        Item(stringResource(Res.string.menu_reload), onClick = DesktopFirestoreCache::reload, shortcut = KeyShortcut(Key.F5))
                        Item(
                            stringResource(Res.string.menu_new),
                            onClick = { /* action */ },
                            icon = painterResource(Res.drawable.dummy)
                        )
                        Item(
                            stringResource(Res.string.menu_open),
                            onClick = { /* action */ },
                            icon = painterResource(Res.drawable.dummy)
                        )
                        Item(stringResource(Res.string.save), onClick = { /* action */ })
                        Separator()
                        Item(stringResource(Res.string.menu_quit), onClick = ::exitApplication)
                    }
                    Menu(stringResource(Res.string.menu_edit)) {
                        Item(stringResource(Res.string.menu_copy), onClick = { /* action */ })
                        Item(stringResource(Res.string.select_paste), onClick = { /* action */ })
                    }
                }
            }
            // WhatsApp links open the WhatsApp desktop app instead of the browser (CP-256).
            CompositionLocalProvider(LocalUriHandler provides DesktopUriHandler()) { App() }
        }
    }
}

@Composable
@Preview(name = "Login Screen (Desktop)", device = Devices.DESKTOP)
fun LoginScreenDesktopPreview() {
    AppTheme {
        LoginContent(
            state = LoginUiState(form = LoginForm(email = "demo@congregationplaner.de", password = "Passwort123")),
            step = LoginStep(
                stepLabel = UiText(Res.string.login_step, listOf(2, 2)),
                title = UiText(Res.string.login_sign_in),
                showCredentials = true,
                canSignIn = true,
            ),
            firebaseStatus = null,
            actions = LoginActions(),
        )
    }
}
