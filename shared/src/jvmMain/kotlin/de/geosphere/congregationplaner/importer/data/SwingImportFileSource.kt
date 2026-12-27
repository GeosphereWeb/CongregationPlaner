package de.geosphere.congregationplaner.importer.data

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_excel_files
import congregationplaner.shared.generated.resources.import_save_as
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

actual fun createImportFileSource(): ImportFileSource = SwingImportFileSource

/** File dialogs of the desktop app; reads and writes the `.xlsx` with [Xlsx]. */
internal object SwingImportFileSource : ImportFileSource {
    override val isAvailable: Boolean = true

    override suspend fun pickTable(title: String): Result<ImportTable?> = withContext(Dispatchers.IO) {
        runCatching {
            chooseFile(title, save = false)?.let { Xlsx.readFirstSheet(ZipArchive.unzip(it.readBytes())) }
        }
    }

    override suspend fun saveTable(fileName: String, table: ImportTable, dateHeaders: Set<String>): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val title = getString(Res.string.import_save_as)
                val file = chooseFile(title, save = true, proposed = fileName) ?: return@runCatching false
                val target = if (file.extension.equals("xlsx", ignoreCase = true)) file else File("${file.path}.xlsx")
                target.writeBytes(ZipArchive.zip(Xlsx.write(table, dateHeaders)))
                true
            }
        }

    private suspend fun chooseFile(title: String, save: Boolean, proposed: String? = null): File? {
        var chosen: File? = null
        val filterName = getString(Res.string.import_excel_files)
        SwingUtilities.invokeAndWait {
            val chooser = JFileChooser().apply {
                dialogTitle = title
                fileFilter = FileNameExtensionFilter(filterName, "xlsx")
                proposed?.let { selectedFile = File(it) }
            }
            val result = if (save) chooser.showSaveDialog(null) else chooser.showOpenDialog(null)
            if (result == JFileChooser.APPROVE_OPTION) chosen = chooser.selectedFile
        }
        return chosen
    }
}
