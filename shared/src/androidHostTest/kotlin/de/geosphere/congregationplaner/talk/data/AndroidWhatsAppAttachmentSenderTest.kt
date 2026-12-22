package de.geosphere.congregationplaner.talk.data

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Parcelable
import android.widget.Toast
import androidx.core.content.FileProvider
import de.geosphere.congregationplaner.auth.data.FirebaseAndroidContextHolder
import de.geosphere.congregationplaner.talk.domain.model.CalendarFile
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verifyOrder
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidWhatsAppAttachmentSenderTest {
    private val tried = mutableListOf<String>()

    @AfterTest
    fun tearDown() {
        FirebaseAndroidContextHolder.activity = null
        unmockkAll()
    }

    private fun recording(installed: (String) -> Boolean): (String) -> Boolean = { pkg ->
        tried += pkg
        installed(pkg)
    }

    @Test
    fun `the jid uses the WhatsApp domain`() {
        assertEquals("491701234567@s.whatsapp.net", whatsAppJid("491701234567"))
    }

    @Test
    fun `launching stops at the first installed app`() {
        assertTrue(launchFirst(WHATSAPP_PACKAGES, recording { true }))

        assertEquals(listOf("com.whatsapp"), tried)
    }

    @Test
    fun `launching falls through to WhatsApp Business`() {
        assertTrue(launchFirst(WHATSAPP_PACKAGES, recording { it == "com.whatsapp.w4b" }))

        assertEquals(listOf("com.whatsapp", "com.whatsapp.w4b"), tried)
    }

    @Test
    fun `launching fails when no WhatsApp is installed`() {
        assertFalse(launchFirst(WHATSAPP_PACKAGES, recording { false }))

        assertEquals(2, tried.size)
    }

    /** WhatsApp drops the text of a shared document, so the user has to be able to paste it. */
    @Test
    fun `the text is on the clipboard and a hint shows before WhatsApp opens`() {
        val clip = mockk<ClipData>()
        val clipboard = mockk<ClipboardManager>(relaxed = true)
        val toast = mockk<Toast>(relaxed = true)
        val directory = Files.createTempDirectory("whatsapp").toFile()
        val activity = mockk<Activity>(relaxed = true) {
            every { cacheDir } returns directory
            every { getSystemService(Context.CLIPBOARD_SERVICE) } returns clipboard
        }
        mockkStatic(FileProvider::class, ClipData::class, Toast::class)
        every { FileProvider.getUriForFile(any(), any(), any()) } returns mockk<Uri>()
        every { ClipData.newPlainText(any(), "Hallo Max") } returns clip
        every { Toast.makeText(any(), PASTE_TEXT_HINT, Toast.LENGTH_LONG) } returns toast
        mockkConstructor(Intent::class)
        every { anyConstructed<Intent>().setType(any()) } returns mockk()
        every { anyConstructed<Intent>().putExtra(any(), any<String>()) } returns mockk()
        every { anyConstructed<Intent>().putExtra(any(), any<Parcelable>()) } returns mockk()
        every { anyConstructed<Intent>().addFlags(any()) } returns mockk()
        every { anyConstructed<Intent>().setPackage(any()) } returns mockk(relaxed = true)
        FirebaseAndroidContextHolder.activity = activity

        val message = WhatsAppMessage("Einladung", "uri", "Hallo Max", "491701234567", CalendarFile("t.ics", "ICS"))
        assertEquals(SendOutcome.SENT, AndroidWhatsAppAttachmentSender.send(message))

        verifyOrder {
            clipboard.setPrimaryClip(clip)
            toast.show()
            activity.startActivity(any())
        }
        directory.deleteRecursively()
    }
}
