package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.CalendarFile
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class ClipboardWhatsAppAttachmentSenderTest {
    private val directory = Files.createTempDirectory("cp-calendar").toFile()
    private val message = WhatsAppMessage(
        "Erinnerung",
        "https://wa.me/49170",
        calendar = CalendarFile("Vortrag-2027-01-17.ics", "BEGIN:VCALENDAR\r\nSUMMARY:Öffentlicher Vortrag\r\n"),
    )

    @Test
    fun `the file is written in UTF-8 and put on the clipboard with the paste hint`() {
        var copied: Transferable? = null
        val sender = ClipboardWhatsAppAttachmentSender(directory) { copied = it }

        assertEquals(SendOutcome.OPEN_LINK_WITH_PASTE_HINT, sender.send(message))

        val file = File(directory, "Vortrag-2027-01-17.ics")
        assertEquals(message.calendar?.content, file.readText(Charsets.UTF_8))
        assertEquals(listOf(file), assertNotNull(copied).getTransferData(DataFlavor.javaFileListFlavor))
    }

    @Test
    fun `the transferable offers only the file list`() {
        val transferable = FileListTransferable(File("a.ics"))

        assertEquals(listOf(DataFlavor.javaFileListFlavor), transferable.transferDataFlavors.toList())
        assertFailsWith<UnsupportedFlavorException> { transferable.getTransferData(DataFlavor.stringFlavor) }
    }

    @Test
    fun `a clipboard failure falls back to the plain link`() {
        val sender = ClipboardWhatsAppAttachmentSender(directory) { error("headless") }

        assertEquals(SendOutcome.OPEN_LINK, sender.send(message))
    }
}
