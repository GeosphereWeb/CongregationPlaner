package de.geosphere.congregationplaner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import de.geosphere.congregationplaner.auth.data.FirebaseSupport
import de.geosphere.congregationplaner.auth.presentation.LoginActions
import de.geosphere.congregationplaner.auth.presentation.LoginContent
import de.geosphere.congregationplaner.auth.presentation.LoginForm
import de.geosphere.congregationplaner.auth.presentation.LoginStep
import de.geosphere.congregationplaner.auth.presentation.LoginUiState
import de.geosphere.congregationplaner.firestore.DesktopFirestoreCache
import de.geosphere.congregationplaner.organization.presentation.selection.InviteLinkInbox
import de.geosphere.congregationplaner.talk.presentation.DesktopUriHandler
import de.geosphere.congregationplaner.theming.AppTheme
import org.jetbrains.compose.resources.painterResource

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
            MenuBar {
                Menu("Datei") {
                    // The desktop app reads Firestore only once and after its own saves (CP-214); changes by
                    // others appear after "reload".
                    Item("Neu laden", onClick = DesktopFirestoreCache::reload, shortcut = KeyShortcut(Key.F5))
                    Item(
                        "Neu",
                        onClick = { /* action */ },
                        icon = painterResource(Res.drawable.dummy)
                    )
                    Item(
                        "Öffnen",
                        onClick = { /* action */ },
                        icon = painterResource(Res.drawable.dummy)
                    )
                    Item("Speichern", onClick = { /* action */ })
                    Separator()
                    Item("Beenden", onClick = ::exitApplication)
                }
                Menu("Bearbeiten") {
                    Item("Kopieren", onClick = { /* action */ })
                    Item("Einfügen", onClick = { /* action */ })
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
            step = LoginStep(stepLabel = "SCHRITT 2 / 2", title = "Anmelden", showCredentials = true, canSignIn = true),
            firebaseStatus = "Firebase verfügbar",
            actions = LoginActions(),
        )
    }
}
