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
 * Opens links on the desktop: WhatsApp links go straight to the WhatsApp app; without the app the browser opens the
 * original wa.me link. Everything else opens as before.
 */
class DesktopUriHandler(private val browse: (String) -> Unit = { Desktop.getDesktop().browse(URI(it)) }) : UriHandler {
    override fun openUri(uri: String) {
        val appUri = whatsAppAppUri(uri)
        if (appUri != null) {
            try {
                browse(appUri)
                return
            } catch (_: IOException) {
                // No WhatsApp app registered for whatsapp:// – fall back to the browser.
            }
        }
        browse(uri)
    }
}
