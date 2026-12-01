package de.geosphere.congregationplaner.notice.data

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import de.geosphere.congregationplaner.auth.data.FirebaseAndroidContextHolder
import de.geosphere.congregationplaner.platform.awaitActivityResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual fun createNoticeFileSource(): NoticeFileSource = AndroidNoticeFileSource

private const val PNG_MIME = "image/png"
private const val PDF_MIME = "application/pdf"

/** The system file dialog (Storage Access Framework). */
internal object AndroidNoticeFileSource : NoticeFileSource {
    override val isAvailable: Boolean get() = FirebaseAndroidContextHolder.activity is ComponentActivity

    override suspend fun pickPng(): Result<PickedPng?> = runCatching {
        val activity = activity()
        val uri =
            activity.awaitActivityResult("cp-notice-file", ActivityResultContracts.OpenDocument(), arrayOf(PNG_MIME))
                ?: return@runCatching null
        withContext(Dispatchers.IO) {
            val bytes = activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Die Datei konnte nicht geöffnet werden.")
            PickedPng(pickedPngName(displayName(activity, uri)), bytes)
        }
    }

    override suspend fun savePdf(fileName: String, bytes: ByteArray): Result<String?> = runCatching {
        val activity = activity()
        val uri =
            activity.awaitActivityResult("cp-notice-file", ActivityResultContracts.CreateDocument(PDF_MIME), fileName)
                ?: return@runCatching null
        withContext(Dispatchers.IO) {
            activity.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Die Datei konnte nicht gespeichert werden.")
            // The system may have renamed the file (e.g. "Aushang (1).pdf"); show what was really created.
            displayName(activity, uri).ifBlank { fileName }
        }
    }

    private fun displayName(activity: ComponentActivity, uri: Uri): String =
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()

    private fun activity(): ComponentActivity = FirebaseAndroidContextHolder.activity as? ComponentActivity
        ?: error("Der Dateidialog braucht eine geöffnete App.")
}
