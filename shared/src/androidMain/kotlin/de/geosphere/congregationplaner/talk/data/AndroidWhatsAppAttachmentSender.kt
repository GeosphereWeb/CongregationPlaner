package de.geosphere.congregationplaner.talk.data

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.whatsapp_paste_toast
import de.geosphere.congregationplaner.auth.data.FirebaseAndroidContextHolder
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import java.io.File

actual fun createWhatsAppAttachmentSender(): WhatsAppAttachmentSender = AndroidWhatsAppAttachmentSender

/** WhatsApp, then WhatsApp Business. */
internal val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

private const val CALENDAR_MIME = "text/calendar"
private const val CALENDAR_CACHE_DIRECTORY = "calendar"
internal const val PASTE_TEXT_HINT = "Text kopiert – in WhatsApp lange drücken und einfügen"

/**
 * Shares text and calendar file with WhatsApp. First directly into the speaker's chat via the unofficial extra `jid`
 * (WhatsApp, then WhatsApp Business); if neither is installed, the system share sheet opens (ADR-0052). Whether
 * WhatsApp silently ignores `jid` cannot be detected. WhatsApp does not take over the text of a document, so it is
 * additionally put on the clipboard.
 */
internal object AndroidWhatsAppAttachmentSender : WhatsAppAttachmentSender {
    override fun send(message: WhatsAppMessage): SendOutcome {
        val activity = FirebaseAndroidContextHolder.activity ?: return SendOutcome.OPEN_LINK
        val calendar = message.calendar ?: return SendOutcome.OPEN_LINK
        return runCatching {
            val directory = File(activity.cacheDir, CALENDAR_CACHE_DIRECTORY).apply { mkdirs() }
            val file = File(directory, calendar.fileName).apply { writeText(calendar.content, Charsets.UTF_8) }
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
            val share = Intent(Intent.ACTION_SEND).apply {
                type = CALENDAR_MIME
                putExtra(Intent.EXTRA_TEXT, message.text)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.copyTextForPasting(message.text)
            val direct = launchFirst(WHATSAPP_PACKAGES) { pkg ->
                activity.tryStart(Intent(share).setPackage(pkg).putExtra("jid", whatsAppJid(message.phone)))
            }
            if (!direct) activity.startActivity(Intent.createChooser(share, null))
            SendOutcome.SENT
        }.getOrDefault(SendOutcome.OPEN_LINK)
    }

    /** A toast, because it stays visible above WhatsApp; a hint inside the app would be covered. */
    private fun Activity.copyTextForPasting(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
        // Falls back to German if the resources cannot be read.
        val hint = runCatching { runBlocking { getString(Res.string.whatsapp_paste_toast) } }
            .getOrDefault(PASTE_TEXT_HINT)
        Toast.makeText(this, hint, Toast.LENGTH_LONG).show()
    }

    private fun Activity.tryStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** The chat address that WhatsApp expects in the `jid` extra. */
internal fun whatsAppJid(phone: String): String = "$phone@s.whatsapp.net"

/** Starts the first package that can be started; `false` if none works. */
internal fun launchFirst(packages: List<String>, tryStart: (String) -> Boolean): Boolean = packages.any(tryStart)
