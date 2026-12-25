package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File

actual fun createWhatsAppAttachmentSender(): WhatsAppAttachmentSender = ClipboardWhatsAppAttachmentSender(
    File(System.getProperty("java.io.tmpdir"), "congregationplaner"),
) { Toolkit.getDefaultToolkit().systemClipboard.setContents(it, null) }

/**
 * WhatsApp Desktop accepts no file from outside: the calendar file goes into [directory] and as a file onto the
 * clipboard, the link opens the chat, and the user pastes it there with Ctrl+V.
 */
internal class ClipboardWhatsAppAttachmentSender(
    private val directory: File,
    private val setClipboard: (Transferable) -> Unit,
) : WhatsAppAttachmentSender {
    override fun send(message: WhatsAppMessage): SendOutcome {
        val calendar = message.calendar ?: return SendOutcome.OPEN_LINK
        return runCatching {
            directory.mkdirs()
            val file = File(directory, calendar.fileName)
            file.writeText(calendar.content, Charsets.UTF_8)
            setClipboard(FileListTransferable(file))
            SendOutcome.OPEN_LINK_WITH_PASTE_HINT
        }.getOrDefault(SendOutcome.OPEN_LINK)
    }
}

/** A single file as a file list, as the Explorer puts it on the clipboard when copying. */
internal class FileListTransferable(private val file: File) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.javaFileListFlavor)

    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.javaFileListFlavor

    override fun getTransferData(flavor: DataFlavor): Any {
        if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
        return listOf(file)
    }
}
