package de.geosphere.congregationplaner.importer.data

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import de.geosphere.congregationplaner.auth.data.FirebaseAndroidContextHolder
import de.geosphere.congregationplaner.importer.domain.model.ImportTable
import de.geosphere.congregationplaner.platform.awaitActivityResult
import de.geosphere.congregationplaner.problem.LocalProblem
import de.geosphere.congregationplaner.problem.LocalProblemException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual fun createImportFileSource(): ImportFileSource = AndroidImportFileSource

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

// Some file managers report .xlsx files only as generic binary data.
private val OPEN_TYPES = arrayOf(XLSX_MIME, "application/octet-stream")

/** The system file dialog (Storage Access Framework); reads and writes the `.xlsx` with [Xlsx]. */
internal object AndroidImportFileSource : ImportFileSource {
    override val isAvailable: Boolean get() = FirebaseAndroidContextHolder.activity is ComponentActivity

    override suspend fun pickTable(title: String): Result<ImportTable?> = runCatching {
        val activity = activity()
        val uri =
            activity.awaitActivityResult("cp-file", ActivityResultContracts.OpenDocument(), OPEN_TYPES)
                ?: return@runCatching null
        withContext(Dispatchers.IO) {
            val bytes = activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw LocalProblemException(LocalProblem.OPEN_FAILED)
            Xlsx.readFirstSheet(ZipArchive.unzip(bytes))
        }
    }

    override suspend fun saveTable(fileName: String, table: ImportTable, dateHeaders: Set<String>): Result<Boolean> =
        runCatching { save(fileName, ZipArchive.zip(Xlsx.write(table, dateHeaders))) }

    private suspend fun save(fileName: String, bytes: ByteArray): Boolean {
        val activity = activity()
        val uri =
            activity.awaitActivityResult("cp-file", ActivityResultContracts.CreateDocument(XLSX_MIME), fileName)
                ?: return false
        withContext(Dispatchers.IO) {
            activity.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: throw LocalProblemException(LocalProblem.SAVE_FAILED)
        }
        return true
    }

    private fun activity(): ComponentActivity = FirebaseAndroidContextHolder.activity as? ComponentActivity
        ?: throw LocalProblemException(LocalProblem.NEEDS_APP)
}
