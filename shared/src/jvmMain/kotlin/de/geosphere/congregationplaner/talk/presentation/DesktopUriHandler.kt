package de.geosphere.congregationplaner.talk.presentation

import androidx.compose.ui.platform.UriHandler
import java.awt.Desktop
import java.io.IOException
import java.net.URI

private const val WA_ME = "https://wa.me/"

/**
 * Turns a `https://wa.me/<number>?text=…` link into `whatsapp://send?phone=<number>&text=…`, which Windows hands to the
 * installed WhatsApp desktop app with the text filled in. Null for any other link.
 */
internal fun whatsAppAppUri(uri: String): String? {
    if (!uri.startsWith(WA_ME)) return null
    val rest = uri.removePrefix(WA_ME)
    val query = rest.substringAfter('?', "")
    return "whatsapp://send?phone=${rest.substringBefore('?')}" + if (query.isEmpty()) "" else "&$query"
}

/**
 * Opens a `whatsapp://` link in the WhatsApp app on Windows; false when that is not possible (other system, no app).
 * `Desktop.browse` cannot be used: on Windows it hands `whatsapp://` to the default browser (CP-257), and
 * `explorer.exe` treats a link with `&` and `%20` as a folder; `url.dll` follows the WhatsApp protocol registration.
 */
internal fun openInWhatsAppApp(
    appUri: String,
    isWindows: Boolean = System.getProperty("os.name").startsWith("Windows"),
    start: (List<String>) -> Process = { ProcessBuilder(it).start() },
): Boolean = try {
    isWindows &&
        start(listOf("reg", "query", "HKCR\\whatsapp")).waitFor() == 0 &&
        start(listOf("rundll32", "url.dll,FileProtocolHandler", appUri)).let { true }
} catch (_: IOException) {
    false
}

/**
 * Opens links on the desktop: WhatsApp links go straight to the WhatsApp app; without the app the browser opens the
 * original wa.me link. Everything else opens as before.
 */
class DesktopUriHandler(
    private val browse: (String) -> Unit = { Desktop.getDesktop().browse(URI(it)) },
    private val openApp: (String) -> Boolean = ::openInWhatsAppApp,
) : UriHandler {
    override fun openUri(uri: String) {
        val appUri = whatsAppAppUri(uri)
        if (appUri != null && openApp(appUri)) return
        browse(uri)
    }
}
