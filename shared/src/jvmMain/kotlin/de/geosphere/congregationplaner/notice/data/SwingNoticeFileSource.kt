package de.geosphere.congregationplaner.notice.data

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_save_as
import congregationplaner.shared.generated.resources.notice_choose_graphic
import congregationplaner.shared.generated.resources.notice_overwrite
import congregationplaner.shared.generated.resources.notice_pdf_files
import congregationplaner.shared.generated.resources.notice_png_files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import java.io.File
import javax.swing.JFileChooser
import javax.swing.JOptionPane
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

actual fun createNoticeFileSource(): NoticeFileSource = SwingNoticeFileSource

/** File dialogs of the desktop app. */
internal object SwingNoticeFileSource : NoticeFileSource {
    override val isAvailable: Boolean = true

    override suspend fun pickPng(): Result<PickedPng?> = withContext(Dispatchers.IO) {
        runCatching {
            val filter = FileNameExtensionFilter(getString(Res.string.notice_png_files), "png")
            chooseFile(getString(Res.string.notice_choose_graphic), save = false, filter = filter)
                ?.let { PickedPng(pickedPngName(it.name), it.readBytes()) }
        }
    }

    override suspend fun savePdf(fileName: String, bytes: ByteArray): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val filter = FileNameExtensionFilter(getString(Res.string.notice_pdf_files), "pdf")
            val title = getString(Res.string.import_save_as)
            val file = chooseFile(title, save = true, filter = filter, proposed = fileName)
                ?: return@runCatching null
            val target = if (file.extension.equals("pdf", ignoreCase = true)) file else File("${file.path}.pdf")
            if (target.exists() && !confirmOverwrite(target.name)) return@runCatching null
            target.writeBytes(bytes)
            target.name
        }
    }

    private suspend fun confirmOverwrite(name: String): Boolean {
        val message = getString(Res.string.notice_overwrite, name)
        val title = getString(Res.string.import_save_as)
        var replace = false
        SwingUtilities.invokeAndWait {
            val answer = JOptionPane.showConfirmDialog(
                null,
                message,
                title,
                JOptionPane.YES_NO_OPTION,
            )
            replace = answer == JOptionPane.YES_OPTION
        }
        return replace
    }

    private fun chooseFile(
        title: String,
        save: Boolean,
        filter: FileNameExtensionFilter,
        proposed: String? = null,
    ): File? {
        var chosen: File? = null
        SwingUtilities.invokeAndWait {
            val chooser = JFileChooser().apply {
                dialogTitle = title
                fileFilter = filter
                proposed?.let { selectedFile = File(it) }
            }
            val result = if (save) chooser.showSaveDialog(null) else chooser.showOpenDialog(null)
            if (result == JFileChooser.APPROVE_OPTION) chosen = chooser.selectedFile
        }
        return chosen
    }
}
